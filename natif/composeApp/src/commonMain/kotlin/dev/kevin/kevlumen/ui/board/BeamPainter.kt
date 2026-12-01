package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.kevin.kevlumen.domain.model.Trace
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Rayons (src/view/beams.ts) : halo additif en quatre passes, cœur blanc, étincelles qui filent le long
 * des rayons, lueurs d'impact au bout des segments et tête lumineuse du rayon qui avance.
 * Les segments à l'écran sont gardés d'une image à l'autre (aucune allocation par image).
 */
class BeamPainter {
    private var n = 0
    private var x1 = FloatArray(INITIAL)
    private var y1 = FloatArray(INITIAL)
    private var x2 = FloatArray(INITIAL)
    private var y2 = FloatArray(INITIAL)
    private var col = IntArray(INITIAL)
    private var sd = FloatArray(INITIAL)
    private var frac = FloatArray(INITIAL)

    private fun ensure(size: Int) {
        if (size <= x1.size) return
        val cap = max(size, x1.size * 2)
        x1 = x1.copyOf(cap)
        y1 = y1.copyOf(cap)
        x2 = x2.copyOf(cap)
        y2 = y2.copyOf(cap)
        col = col.copyOf(cap)
        sd = sd.copyOf(cap)
        frac = frac.copyOf(cap)
    }

    /** Segments dévoilés jusqu'à [reveal], en px ; plateau en ([ox], [oy]), cases de [cs] px. */
    fun layout(
        tr: Trace,
        ox: Float,
        oy: Float,
        cs: Float,
        reveal: Double,
    ) {
        ensure(tr.segments.size)
        n = 0
        for (s in tr.segments) {
            if (s.d0 >= reveal) continue
            val f = if (s.d1 <= reveal) 1.0 else (reveal - s.d0) / (s.d1 - s.d0)
            x1[n] = ox + ((s.x0 + HALF) * cs).toFloat()
            y1[n] = oy + ((s.y0 + HALF) * cs).toFloat()
            x2[n] = ox + ((s.x0 + (s.x1 - s.x0) * f + HALF) * cs).toFloat()
            y2[n] = oy + ((s.y0 + (s.y1 - s.y0) * f + HALF) * cs).toFloat()
            col[n] = s.color
            sd[n] = s.d0.toFloat()
            frac[n] = f.toFloat()
            n++
        }
    }

    /** [marks] : symboles de couleur posés au départ de chaque tronçon de rayon. */
    fun DrawScope.draw(
        cs: Float,
        t: Float,
        marks: Boolean = false,
    ) {
        val fl = 1f + .06f * sin(t * 7.3f) + .04f * sin(t * 13.1f)
        for ((w, a) in PASSES) {
            val width = max(1f, cs * w * fl)
            for (k in 0 until n) {
                drawLine(
                    RayColors.of(col[k], a),
                    Offset(x1[k], y1[k]),
                    Offset(x2[k], y2[k]),
                    width,
                    StrokeCap.Round,
                    blendMode = BlendMode.Plus,
                )
            }
        }
        val core = max(1f, cs * .02f)
        for (k in 0 until n) {
            drawLine(
                white(
                    if (col[k] ==
                        7
                    ) {
                        .9f
                    } else {
                        .55f
                    },
                ),
                Offset(x1[k], y1[k]),
                Offset(x2[k], y2[k]),
                core,
                StrokeCap.Round,
                blendMode = BlendMode.Plus,
            )
        }
        sparks(cs, t)
        for (k in 0 until n) if (frac[k] >= 1f) glow(GlowSprites.get(col[k], 0f, .35f, 0f), x2[k], y2[k], cs * .32f)
        for (k in 0 until n) if (frac[k] < 1f) glow(GlowSprites.get(col[k], .9f, .6f, .3f), x2[k], y2[k], cs * .4f)
        if (marks) beamMarks(cs)
    }

    /**
     * Symboles de couleur des rayons : un groupe par tronçon, à la limite de la case de départ et de la
     * suivante (jamais sur une pièce), dès que le rayon y est arrivé. Le groupe longe le rayon sur sa
     * droite : deux rayons qui se croisent en sens inverse gardent chacun leurs symboles lisibles.
     */
    private fun DrawScope.beamMarks(cs: Float) {
        val at = cs * MARK_AT
        for (k in 0 until n) {
            val len = hypot(x2[k] - x1[k], y2[k] - y1[k])
            if (len < at) continue
            val ux = (x2[k] - x1[k]) / len
            val uy = (y2[k] - y1[k]) / len
            val side = cs * MARK_SIDE
            drawColorMarks(col[k], x1[k] + ux * at - uy * side, y1[k] + uy * at + ux * side, cs * MARK_SIZE, MARK_ALPHA)
        }
    }

    private fun DrawScope.sparks(
        cs: Float,
        t: Float,
    ) {
        val sp = cs * 1.3f
        val half = cs * .14f
        for (k in 0 until n) {
            val len = hypot(x2[k] - x1[k], y2[k] - y1[k])
            if (len < 1f) continue
            val ph = ((t * cs * 2.6f) - sd[k] * cs) % sp
            val ux = (x2[k] - x1[k]) / len
            val uy = (y2[k] - y1[k]) / len
            val img = GlowSprites.get(col[k], .55f, .35f, .4f)
            var d = ((ph % sp) + sp) % sp
            while (d < len) {
                glow(img, x1[k] + ux * d, y1[k] + uy * d, half)
                d += sp
            }
        }
    }

    private companion object {
        const val INITIAL = 64
        const val HALF = 0.5
        const val MARK_AT = .5f
        const val MARK_SIDE = .17f
        const val MARK_SIZE = .1f
        const val MARK_ALPHA = .92f

        /** Passes du halo : largeur relative à la case, opacité. */
        val PASSES = arrayOf(.46f to .035f, .26f to .08f, .13f to .2f, .055f to .55f)
    }
}

private val SPRITE_SIZE = IntSize(GlowSprites.SIZE, GlowSprites.SIZE)

/** Lueur pré-rendue de rayon [r] centrée en ([x], [y]), additive. */
fun DrawScope.glow(
    img: androidx.compose.ui.graphics.ImageBitmap,
    x: Float,
    y: Float,
    r: Float,
    alpha: Float = 1f,
) {
    val d = (r * 2).roundToInt().coerceAtLeast(1)
    drawImage(
        img,
        srcOffset = IntOffset.Zero,
        srcSize = SPRITE_SIZE,
        dstOffset = IntOffset((x - r).roundToInt(), (y - r).roundToInt()),
        dstSize = IntSize(d, d),
        alpha = alpha,
        blendMode = BlendMode.Plus,
    )
}
