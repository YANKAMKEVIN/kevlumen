package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import dev.kevin.kevlumen.domain.model.Hint
import dev.kevin.kevlumen.domain.model.TraySlot
import dev.kevin.kevlumen.presentation.board.BoardLayout
import kotlin.math.sin

/** Couleur du choix d'une pile (accent de l'interface, comme le curseur clavier du jeu web). */
val SELECT_COLOR = Color(0xFFB9A8FF)

/** Dessine [block] avec une opacité d'ensemble [alpha] (calque limité à [bounds]). */
fun DrawScope.withAlpha(
    alpha: Float,
    bounds: Rect,
    block: DrawScope.() -> Unit,
) {
    if (alpha >= 1f) {
        block()
        return
    }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(bounds, Paint().apply { this.alpha = alpha })
        block()
        canvas.restore()
    }
}

/** Plateau (src/view/board.ts) : cadre de verre, cases en damier très doux, case survolée. [k] : px par dp. */
fun DrawScope.drawBoard(
    lay: BoardLayout,
    hover: Int,
    k: Float,
) {
    val cs = lay.cs * k
    val ox = lay.ox * k
    val oy = lay.oy * k
    val bw = lay.w * cs
    val bh = lay.h * cs
    drawRoundRect(rgba(18, 14, 38, .55f), Offset(ox - 10 * k, oy - 10 * k), Size(bw + 20 * k, bh + 20 * k), CornerRadius(22 * k))
    drawRoundRect(white(.08f), Offset(ox - 10 * k, oy - 10 * k), Size(bw + 20 * k, bh + 20 * k), CornerRadius(22 * k), style = Stroke(k))
    val r = CornerRadius(cs * .16f)
    for (y in 0 until lay.h) {
        for (x in 0 until lay.w) {
            drawRoundRect(
                white(if ((x + y) % 2 == 1) .028f else .04f),
                Offset(ox + x * cs + 3 * k, oy + y * cs + 3 * k),
                Size(cs - 6 * k, cs - 6 * k),
                r,
            )
        }
    }
    if (hover >= 0) {
        val tl = Offset(ox + (hover % lay.w) * cs + 3 * k, oy + (hover / lay.w) * cs + 3 * k)
        val sz = Size(cs - 6 * k, cs - 6 * k)
        drawRoundRect(white(.06f), tl, sz, r)
        drawRoundRect(white(.45f), tl, sz, r, style = Stroke(1.5f * k))
    }
}

/** Fantôme de l'indice : cadre pointillé doré, pièce à poser en transparence, ou croix sur la pièce à retirer. */
@Suppress("LongParameterList")
fun DrawScope.drawHint(
    h: Hint,
    x: Float,
    y: Float,
    cs: Float,
    t: Float,
    k: Float,
    marks: Boolean = false,
) {
    val p = .5f + .5f * sin(t * 6)
    drawRoundRect(
        rgba(255, 230, 140, .5f + .4f * p),
        Offset(x - cs / 2 + 4 * k, y - cs / 2 + 4 * k),
        Size(cs - 8 * k, cs - 8 * k),
        CornerRadius(cs * .18f),
        style = Stroke(2 * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * k, 5 * k), t * 20 * k)),
    )
    val kind = h.kind
    if (!h.remove && kind != null) {
        withAlpha(.45f + .25f * p, Rect(x - cs, y - cs, x + cs, y + cs)) {
            drawPiece(PieceLook(kind, h.c, angleFor(kind, h.o)), x, y, cs, PieceOpts(marks = marks), t, k)
        }
    } else {
        val c = rgba(255, 120, 140, .6f + .3f * p)
        drawLine(c, Offset(x - cs * .2f, y - cs * .2f), Offset(x + cs * .2f, y + cs * .2f), 3 * k)
        drawLine(c, Offset(x + cs * .2f, y - cs * .2f), Offset(x - cs * .2f, y + cs * .2f), 3 * k)
    }
}

/** Cristal que l'indice sert : un anneau doré qui bat autour de lui, le temps de l'indice. */
fun DrawScope.drawHintTarget(
    x: Float,
    y: Float,
    cs: Float,
    t: Float,
    k: Float,
) {
    val p = .5f + .5f * sin(t * 6)
    drawCircle(rgba(255, 230, 140, .35f + .45f * p), cs * (.4f + .04f * p), Offset(x, y), style = Stroke(2 * k))
}

/**
 * Réserve : cadre de verre, une pile par sorte avec sa pièce et son compteur ; la pile choisie d'un
 * toucher est entourée. [digits] : chiffres déjà mesurés (compteurs).
 */
@Suppress("LongParameterList")
fun DrawScope.drawTray(
    lay: BoardLayout,
    tray: List<TraySlot>,
    t: Float,
    selected: Int,
    k: Float,
    digits: (Int) -> TextLayoutResult,
    marks: Boolean = false,
) {
    if (tray.isEmpty() || lay.slots.isEmpty()) return
    val s0 = lay.slots.first()
    val sl = lay.slots.last()
    val padd = 14f
    val x0 = (s0.x - s0.s / 2 - padd) * k
    val y0 = (s0.y - s0.s / 2 - padd) * k
    val x1 = (sl.x + sl.s / 2 + padd) * k
    val y1 = (sl.y + sl.s / 2 + padd) * k
    drawRoundRect(rgba(22, 17, 44, .6f), Offset(x0, y0), Size(x1 - x0, y1 - y0), CornerRadius(22 * k))
    drawRoundRect(white(.1f), Offset(x0, y0), Size(x1 - x0, y1 - y0), CornerRadius(22 * k), style = Stroke(k))
    for (s in lay.slots) {
        val tp = tray.getOrNull(s.i) ?: continue
        val cx = s.x * k
        val cy = s.y * k
        val sz = s.s * k
        val tl = Offset(cx - sz / 2, cy - sz / 2)
        drawRoundRect(white(if (tp.n > 0) .06f else .02f), tl, Size(sz, sz), CornerRadius(16 * k))
        drawRoundRect(white(if (tp.n > 0) .16f else .05f), tl, Size(sz, sz), CornerRadius(16 * k), style = Stroke(k))
        withAlpha(if (tp.n > 0) 1f else EMPTY_ALPHA, Rect(tl, Size(sz, sz))) {
            drawPiece(PieceLook(tp.kind, tp.c, angleFor(tp.kind, 0)), cx, cy, sz * .92f, PieceOpts(marks = marks), t, k)
        }
        if (s.i == selected) {
            drawRoundRect(
                SELECT_COLOR,
                Offset(tl.x - 4 * k, tl.y - 4 * k),
                Size(sz + 8 * k, sz + 8 * k),
                CornerRadius(19 * k),
                style = Stroke(2.5f * k),
            )
        }
        if (tp.n > 0) {
            val bx = cx + sz / 2 - 6 * k
            val by = cy - sz / 2 + 6 * k
            drawCircle(Color(0xFFEFEAFF), 10 * k, Offset(bx, by))
            val txt = digits(tp.n)
            drawText(txt, topLeft = Offset(bx - txt.size.width / 2f, by - txt.size.height / 2f))
        }
    }
}

/** Ombre portée douce sous la pièce tenue en main. */
fun DrawScope.heldShadow(
    x: Float,
    y: Float,
    s: Float,
) {
    drawCircle(
        Brush.radialGradient(listOf(Color(0x80000000), Color(0x00000000)), Offset(x, y + s * .12f), s * .6f),
        radius = s * .6f,
        center = Offset(x, y + s * .12f),
    )
}

private const val EMPTY_ALPHA = .22f
