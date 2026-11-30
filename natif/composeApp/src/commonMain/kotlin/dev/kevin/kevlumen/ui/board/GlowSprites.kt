package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RadialGradientShader

/**
 * Lueurs rondes pré-rendues (src/view/particles.ts) : blanc au centre (opacité [core]), puis la couleur
 * (opacité [mid] à la position [at]), jusqu'au transparent. Aucun dégradé n'est créé pendant l'image :
 * étincelles, éclats et lueurs d'impact sont des copies de ces images.
 */
object GlowSprites {
    const val SIZE = 64
    private val cache = HashMap<Long, ImageBitmap>()

    fun get(
        c: Int,
        core: Float,
        mid: Float,
        at: Float,
    ): ImageBitmap {
        val key = (c.toLong() shl 48) or (q(core) shl 32) or (q(mid) shl 16) or q(at)
        return cache.getOrPut(key) { render(c, core, mid, at) }
    }

    private fun q(v: Float): Long = (v * 1000).toLong() and 0xFFFF

    private fun render(
        c: Int,
        core: Float,
        mid: Float,
        at: Float,
    ): ImageBitmap {
        val img = ImageBitmap(SIZE, SIZE)
        val h = SIZE / 2f
        val paint =
            Paint().apply {
                shader =
                    RadialGradientShader(
                        center = Offset(h, h),
                        radius = h,
                        colors = listOf(if (core > 0f) white(core) else RayColors.of(c, mid), RayColors.of(c, mid), RayColors.of(c, 0f)),
                        colorStops = listOf(0f, at.coerceIn(0.001f, 0.999f), 1f),
                    )
            }
        Canvas(img).drawRect(Rect(0f, 0f, SIZE.toFloat(), SIZE.toFloat()), paint)
        return img
    }
}
