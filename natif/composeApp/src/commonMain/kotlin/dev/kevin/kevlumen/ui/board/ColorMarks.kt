package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Symboles de couleur : la couleur ne porte jamais seule une information. Chaque couleur primaire a sa
 * forme (triangle pour le rouge, carré pour le vert, rond pour le bleu) et une couleur composée porte
 * les formes de ses composantes, de gauche à droite : un cristal jaune montre un triangle et un carré.
 */
object ColorMarks {
    const val RED = 1
    const val GREEN = 2
    const val BLUE = 4

    /** Composantes primaires de la couleur [c] (bits rouge, vert, bleu), dans l'ordre d'affichage. */
    fun parts(c: Int): List<Int> = PRIMARIES.filter { c and it != 0 }

    /** Signature lisible sans couleur : une lettre par forme (T, C, R), unique pour chaque couleur. */
    fun signature(c: Int): String =
        parts(c).joinToString("") {
            when (it) {
                RED -> "T"
                GREEN -> "C"
                else -> "R"
            }
        }

    private val PRIMARIES = listOf(RED, GREEN, BLUE)
}

/** Encre sombre sous les symboles (contour), pour qu'ils se lisent sur un cristal allumé comme éteint. */
private val MARK_INK = Color(0xE607060F)
private val MARK_FILL = Color(0xFFFFFFFF)

/**
 * Dessine les symboles de la couleur [c] centrés en ([cx], [cy]) ; [size] : côté d'un symbole (réduit
 * quand la couleur en porte plusieurs), [alpha] : opacité d'ensemble, [plate] : pastille sombre dessous
 * (sur un rayon, où le halo noierait les symboles). Rien pour une couleur nulle.
 */
fun DrawScope.drawColorMarks(
    c: Int,
    cx: Float,
    cy: Float,
    size: Float,
    alpha: Float = 1f,
    plate: Boolean = false,
) {
    val parts = ColorMarks.parts(c)
    if (parts.isEmpty() || size <= 0f) return
    val one = size * MARK_SCALE[parts.size - 1]
    val gap = one * MARK_GAP
    val total = parts.size * one + (parts.size - 1) * gap
    if (plate) {
        val h = one * (1f + 2 * PLATE_PAD)
        val w = total + 2 * one * PLATE_PAD
        drawRoundRect(
            MARK_PLATE.copy(alpha = MARK_PLATE.alpha * alpha),
            Offset(cx - w / 2, cy - h / 2),
            Size(w, h),
            CornerRadius(h / 2, h / 2),
        )
    }
    var x = cx - total / 2 + one / 2
    for (p in parts) {
        drawMark(p, x, cy, one, alpha)
        x += one + gap
    }
}

private fun DrawScope.drawMark(
    primary: Int,
    x: Float,
    y: Float,
    size: Float,
    alpha: Float,
) {
    val h = size / 2
    val outline = Stroke(size * MARK_OUTLINE)
    val ink = MARK_INK.copy(alpha = MARK_INK.alpha * alpha)
    val fill = MARK_FILL.copy(alpha = alpha)
    when (primary) {
        ColorMarks.RED -> {
            val tri =
                Path().apply {
                    moveTo(x, y - h)
                    lineTo(x + h, y + h * TRIANGLE_BASE)
                    lineTo(x - h, y + h * TRIANGLE_BASE)
                    close()
                }
            drawPath(tri, ink, style = outline)
            drawPath(tri, fill)
        }
        ColorMarks.GREEN -> {
            val side = size * SQUARE_SIDE
            val tl = Offset(x - side / 2, y - side / 2)
            drawRect(ink, tl, Size(side, side), style = outline)
            drawRect(fill, tl, Size(side, side))
        }
        else -> {
            drawCircle(ink, h * CIRCLE_RADIUS, Offset(x, y), style = outline)
            drawCircle(fill, h * CIRCLE_RADIUS, Offset(x, y))
        }
    }
}

private const val MARK_GAP = .5f
private const val MARK_OUTLINE = .3f
private const val PLATE_PAD = .42f
private val MARK_PLATE = Color(0xD907060F)

/** Taille relative d'un symbole selon qu'il y en a un, deux ou trois. */
private val MARK_SCALE = floatArrayOf(1f, .88f, .76f)
private const val TRIANGLE_BASE = .82f
private const val SQUARE_SIDE = .84f
private const val CIRCLE_RADIUS = .96f
