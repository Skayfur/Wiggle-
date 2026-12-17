package com.example.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FbxMeshData
import com.example.model.FbxParseResult
import com.example.model.FbxModelParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object FbxSoftwareRenderer {
    private val previewCache = object : LruCache<String, Bitmap>(24) {}

    suspend fun getOrCreateStaticPreview(
        filePath: String,
        sizePx: Int = 220
    ): Bitmap? {
        val key = "${filePath}_$sizePx"
        previewCache.get(key)?.let { return it }
        val result = withContext(Dispatchers.Default) {
            val parse = FbxModelParser.parseFile(File(filePath))
            if (parse is FbxParseResult.Success) {
                renderMesh(
                    mesh = parse.mesh,
                    width = sizePx,
                    height = sizePx,
                    yawRad = 0.55f,
                    pitchRad = 0.35f,
                    zoom = 1.0f,
                    showWireframe = false
                )
            } else {
                null
            }
        }
        if (result != null) {
            previewCache.put(key, result)
        }
        return result
    }

    fun renderMesh(
        mesh: FbxMeshData,
        width: Int,
        height: Int,
        yawRad: Float,
        pitchRad: Float,
        zoom: Float,
        showWireframe: Boolean = false,
        bgArgb: Int = 0xFF171920.toInt(),
        baseR: Float = 212f,
        baseG: Float = 205f,
        baseB: Float = 196f
    ): Bitmap {
        val w = width.coerceIn(64, 720)
        val h = height.coerceIn(64, 720)
        val pixels = IntArray(w * h) { bgArgb }
        val zBuffer = FloatArray(w * h) { Float.NEGATIVE_INFINITY }

        // Subtle studio radial vignette background
        val halfW = w * 0.5f
        val halfH = h * 0.5f
        val scalePx = min(w, h) * 0.42f * zoom.coerceIn(0.45f, 3.2f)

        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        val cosP = cos(pitchRad)
        val sinP = sin(pitchRad)

        val vCount = mesh.vertexCount
        val verts = mesh.vertices
        val projX = FloatArray(vCount)
        val projY = FloatArray(vCount)
        val projZ = FloatArray(vCount)

        val cameraDist = 3.2f
        for (i in 0 until vCount) {
            val vx = verts[i * 3]
            val vy = verts[i * 3 + 1]
            val vz = verts[i * 3 + 2]

            // Rotate around Y (yaw)
            val rx = vx * cosY + vz * sinY
            val rz1 = -vx * sinY + vz * cosY

            // Rotate around X (pitch)
            val ry = vy * cosP - rz1 * sinP
            val rz = vy * sinP + rz1 * cosP

            val depth = (cameraDist - rz).coerceAtLeast(0.4f)
            val persp = cameraDist / depth
            projX[i] = halfW + rx * scalePx * persp
            projY[i] = halfH - ry * scalePx * persp
            projZ[i] = rz
        }

        // Studio three-point clay lighting (normalized)
        val lx = 0.46f
        val ly = 0.68f
        val lz = 0.57f
        val bx = -0.58f
        val by = -0.35f
        val bz = -0.45f

        val indices = mesh.indices
        val triCount = indices.size / 3
        for (t in 0 until triCount) {
            val i0 = indices[t * 3]
            val i1 = indices[t * 3 + 1]
            val i2 = indices[t * 3 + 2]
            if (i0 < 0 || i1 < 0 || i2 < 0 || i0 >= vCount || i1 >= vCount || i2 >= vCount) continue

            val x0 = projX[i0]; val y0 = projY[i0]; val z0 = projZ[i0]
            val x1 = projX[i1]; val y1 = projY[i1]; val z1 = projZ[i1]
            val x2 = projX[i2]; val y2 = projY[i2]; val z2 = projZ[i2]

            // Screen-space signed area for backface culling + winding stability
            val area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
            if (area == 0f) continue

            // Compute view-space rotated triangle normal directly from rotated positions
            val ax = x1 - x0
            val ay = y1 - y0
            val az = z1 - z0
            val bxv = x2 - x0
            val byv = y2 - y0
            val bzv = z2 - z0

            // Invert screen Y sign so normal aligns with camera +Z
            var nx = ay * bzv - az * byv
            var ny = -(az * bxv - ax * bzv)
            var nz = -(ax * byv - ay * bxv)
            if (nz < 0f) {
                // Allow double-sided geometry from heterogeneous artist FBX exports cleanly
                nx = -nx; ny = -ny; nz = -nz
            }
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen <= 1e-6f) continue
            nx /= nLen; ny /= nLen; nz /= nLen

            val keyLight = max(0f, nx * lx + ny * ly + nz * lz)
            val rimLight = max(0f, nx * bx + ny * by + nz * bz) * 0.24f
            val ambient = 0.22f
            val shade = (ambient + keyLight * 0.78f + rimLight).coerceIn(0.14f, 1.08f)

            val r = (baseR * shade).roundToInt().coerceIn(0, 255)
            val g = (baseG * shade).roundToInt().coerceIn(0, 255)
            val b = (baseB * shade).roundToInt().coerceIn(0, 255)
            val triColor = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

            val minX = max(0, floorInt(min(x0, min(x1, x2))))
            val maxX = min(w - 1, ceilInt(max(x0, max(x1, x2))))
            val minY = max(0, floorInt(min(y0, min(y1, y2))))
            val maxY = min(h - 1, ceilInt(max(y0, max(y1, y2))))
            if (minX > maxX || minY > maxY) continue

            val invArea = 1f / area
            for (py in minY..maxY) {
                val sy = py + 0.5f
                val rowOffset = py * w
                for (px in minX..maxX) {
                    val sx = px + 0.5f
                    val w0 = ((x1 - sx) * (y2 - sy) - (y1 - sy) * (x2 - sx)) * invArea
                    val w1 = ((x2 - sx) * (y0 - sy) - (y2 - sy) * (x0 - sx)) * invArea
                    val w2 = 1f - w0 - w1
                    if (w0 >= -0.001f && w1 >= -0.001f && w2 >= -0.001f) {
                        val z = w0 * z0 + w1 * z1 + w2 * z2
                        val pIdx = rowOffset + px
                        if (z > zBuffer[pIdx]) {
                            zBuffer[pIdx] = z
                            pixels[pIdx] = if (showWireframe && (w0 < 0.045f || w1 < 0.045f || w2 < 0.045f)) {
                                0xFF3E4556.toInt()
                            } else {
                                triColor
                            }
                        }
                    }
                }
            }
        }

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        return bitmap
    }

    private fun floorInt(v: Float): Int = kotlin.math.floor(v).toInt()
    private fun ceilInt(v: Float): Int = kotlin.math.ceil(v).toInt()
}

@Composable
fun FbxModelViewer(
    filePath: String,
    interactive: Boolean = true,
    showControls: Boolean = true,
    resolutionPx: Int = 320,
    resetOrbitLabel: String = "Reset",
    wireframeLabel: String = "Wireframe",
    modifier: Modifier = Modifier
) {
    val parseResult by produceState<FbxParseResult?>(initialValue = null, key1 = filePath) {
        value = withContext(Dispatchers.IO) {
            FbxModelParser.parseFile(File(filePath))
        }
    }

    var yawRad by remember(filePath) { mutableFloatStateOf(0.55f) }
    var pitchRad by remember(filePath) { mutableFloatStateOf(0.32f) }
    var zoom by remember(filePath) { mutableFloatStateOf(1.0f) }
    var showWireframe by remember(filePath) { mutableStateOf(false) }

    val mesh = (parseResult as? FbxParseResult.Success)?.mesh
    val renderedBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = mesh,
        key2 = yawRad,
        key3 = Triple(pitchRad, zoom, showWireframe)
    ) {
        if (mesh != null) {
            val bmp = withContext(Dispatchers.Default) {
                FbxSoftwareRenderer.renderMesh(
                    mesh = mesh,
                    width = resolutionPx,
                    height = resolutionPx,
                    yawRad = yawRad,
                    pitchRad = pitchRad,
                    zoom = zoom,
                    showWireframe = showWireframe
                )
            }
            value = bmp.asImageBitmap()
        }
    }

    val orbitModifier = if (interactive) {
        Modifier.pointerInput(filePath) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                yawRad += dragAmount.x * 0.012f
                pitchRad = (pitchRad + dragAmount.y * 0.012f).coerceIn(-1.45f, 1.45f)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(Color(0xFF171920))
            .then(orbitModifier),
        contentAlignment = Alignment.Center
    ) {
        when (val state = parseResult) {
            null -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp
                )
            }
            is FbxParseResult.Failure -> {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = "FBX",
                        tint = Color(0xFF9EA5B8),
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = File(filePath).name,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9EA5B8),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            is FbxParseResult.Success -> {
                val img = renderedBitmap
                if (img != null) {
                    Image(
                        bitmap = img,
                        contentDescription = "3D FBX Model",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Compact badge in top-start
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = null,
                            tint = Color(0xFFD99B38),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "FBX · ${state.mesh.triangleCount} tris",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                if (showControls && interactive) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.55f) },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("fbx_zoom_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomOut,
                                        contentDescription = "Zoom out",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.8f) },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("fbx_zoom_in_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = "Zoom in",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showWireframe = !showWireframe },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("fbx_wireframe_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GridOn,
                                        contentDescription = wireframeLabel,
                                        tint = if (showWireframe) Color(0xFFD99B38) else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        yawRad = 0.55f
                                        pitchRad = 0.32f
                                        zoom = 1.0f
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("fbx_reset_orbit_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = resetOrbitLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FbxStaticThumbnail(
    filePath: String,
    modifier: Modifier = Modifier
) {
    val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = filePath) {
        value = FbxSoftwareRenderer.getOrCreateStaticPreview(filePath, sizePx = 220)?.asImageBitmap()
    }
    Box(
        modifier = modifier.background(Color(0xFF171920)),
        contentAlignment = Alignment.Center
    ) {
        val img = bmp
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = "3D FBX Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.ViewInAr,
                contentDescription = "3D FBX",
                tint = Color(0xFFD99B38),
                modifier = Modifier.size(28.dp)
            )
        }
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
        ) {
            Text(
                text = "3D",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD99B38),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
