package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.graphics.Color

/** Couleurs des rayons (src/view/color.ts) : une par combinaison de bits, gris pour 0. */
object RayColors {
    private val RGB =
        arrayOf(
            intArrayOf(120, 110, 150),
            intArrayOf(255, 64, 92),
            intArrayOf(64, 255, 128),
            intArrayOf(255, 214, 70),
            intArrayOf(70, 120, 255),
            intArrayOf(255, 70, 230),
            intArrayOf(70, 240, 255),
            intArrayOf(255, 255, 255),
        )

    /** Composantes rouge, verte et bleue (0..255) du rayon [c] : sert aux contrôles de lisibilité. */
    fun rgb(c: Int): IntArray = RGB[c and MASK].copyOf()

    /** Couleur du rayon [c] (bits RVB) avec l'opacité [a]. */
    fun of(
        c: Int,
        a: Float,
    ): Color {
        val k = RGB[c and MASK]
        return Color(k[0], k[1], k[2], (a.coerceIn(0f, 1f) * FULL).toInt())
    }

    private const val MASK = 7
    private const val FULL = 255
}

/** Blanc d'opacité [a]. */
fun white(a: Float) = Color(1f, 1f, 1f, a.coerceIn(0f, 1f))

/** Couleur RVB 0..255 d'opacité [a]. */
fun rgba(
    r: Int,
    g: Int,
    b: Int,
    a: Float,
) = Color(r, g, b, (a.coerceIn(0f, 1f) * 255).toInt())
