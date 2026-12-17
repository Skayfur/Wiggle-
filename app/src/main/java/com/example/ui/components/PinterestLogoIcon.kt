package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.fill.PinterestLogo
import com.example.data.StudioIconPack

private const val PINTEREST_LOGO_PATH_DATA =
    "M12.017 0C5.396 0 .029 5.367.029 11.987c0 5.079 3.158 9.417 7.618 11.162" +
        "-.105-.949-.199-2.403.041-3.439.219-.937 1.406-5.957 1.406-5.957s-.359-.72-.359-1.781" +
        "c0-1.668.967-2.914 2.171-2.914 1.023 0 1.518.769 1.518 1.69" +
        " 0 1.029-.655 2.568-.994 3.995-.283 1.194.599 2.169 1.777 2.169" +
        " 2.133 0 3.772-2.249 3.772-5.495 0-2.873-2.064-4.882-5.012-4.882" +
        "-3.414 0-5.418 2.561-5.418 5.207 0 1.031.397 2.138.893 2.738" +
        ".098.119.112.224.083.345l-.333 1.36c-.053.22-.174.267-.402.161" +
        "-1.499-.698-2.436-2.889-2.436-4.649 0-3.785 2.75-7.262 7.929-7.262" +
        " 4.163 0 7.398 2.967 7.398 6.931 0 4.136-2.607 7.464-6.227 7.464" +
        "-1.216 0-2.359-.631-2.75-1.378l-.748 2.853c-.271 1.043-1.002 2.35-1.492 3.146" +
        " 1.124.347 2.317.535 3.554.535 6.607 0 11.985-5.365 11.985-11.987" +
        "C23.97 5.39 18.592.026 11.985.026L12.017 0z"

private val PINTEREST_BRAND_RED = Color(0xFFE60023)

@Composable
fun PinterestLogoIcon(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    useBrandColors: Boolean = true,
    tint: Color = PINTEREST_BRAND_RED
) {
    if (LocalStudioIconPack.current == StudioIconPack.PHOSPHOR) {
        Icon(
            imageVector = PhosphorIcons.Fill.PinterestLogo,
            contentDescription = contentDescription,
            tint = if (useBrandColors) PINTEREST_BRAND_RED else tint,
            modifier = modifier.size(size)
        )
        return
    }
    val unitPath = remember {
        PathParser().parsePathString(PINTEREST_LOGO_PATH_DATA).toPath()
    }
    val semanticsMod = if (!contentDescription.isNullOrBlank()) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticsMod.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val scale = minOf(sx, sy)
        val dx = (this.size.width - 24f * scale) * 0.5f
        val dy = (this.size.height - 24f * scale) * 0.5f

        if (useBrandColors) {
            drawCircle(
                color = Color.White,
                radius = 10.8f * scale,
                center = Offset(dx + 12f * scale, dy + 12f * scale)
            )
        }

        val scaledPath = Path().apply {
            addPath(unitPath)
            val m = Matrix()
            m.translate(dx, dy)
            m.scale(scale, scale)
            transform(m)
        }
        drawPath(
            path = scaledPath,
            color = if (useBrandColors) PINTEREST_BRAND_RED else tint
        )
    }
}
