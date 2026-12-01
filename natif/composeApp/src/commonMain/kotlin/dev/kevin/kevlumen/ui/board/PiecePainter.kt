package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevlumen.domain.model.PieceKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Ce qu'il faut savoir pour dessiner une pièce : sorte, couleur, angle affiché, rebond. */
data class PieceLook(
    val kind: PieceKind,
    val c: Int? = null,
    val angle: Float = 0f,
    val pop: Float = 0f,
)

/**
 * Options : éclat d'un cristal (0..1), couleur reçue, cristal satisfait ; anneau des pièces fixes
 * orientables, halo des pièces mobiles ; [noGlow] : sans le grand halo (icônes de l'aide) ;
 * [marks] : symboles de couleur sur les cristaux, les sources et les filtres.
 */
data class PieceOpts(
    val lit: Float = 0f,
    val got: Int = 0,
    val ok: Boolean = false,
    val ring: Boolean = false,
    val base: Boolean = false,
    val noGlow: Boolean = false,
    val marks: Boolean = false,
)

private const val TAU = (2 * PI).toFloat()

/** Côté d'un symbole de couleur, en part de la case. */
private const val MARK_SIZE = .13f
private const val SPLITTER_DIAMOND = .12f
private val NONE = PieceOpts()

/**
 * Dessin d'une pièce, au trait près celui du jeu web (src/view/pieces.ts), centrée en ([x], [y]) dans
 * une case de [s] px, au temps [t] (s). [u] : taille d'un point d'écran en px (traits fins).
 */
@Suppress("LongParameterList")
fun DrawScope.drawPiece(
    g: PieceLook,
    x: Float,
    y: Float,
    s: Float,
    opt: PieceOpts = NONE,
    t: Float = 0f,
    u: Float = 1f,
) {
    translate(x, y) {
        val sc = 1f + g.pop
        scale(sc, sc, pivot = Offset.Zero) {
            when (g.kind) {
                PieceKind.WALL -> drawWall(s, u)
                PieceKind.SRC -> drawSource(g, x, s, t, u, opt.marks)
                PieceKind.MIR, PieceKind.SPL -> drawMirror(g, s, opt, t, u)
                PieceKind.PRI -> drawPrism(g, s, opt, u)
                PieceKind.FLT -> drawFilter(g, s, opt, u)
                PieceKind.CRYS -> drawCrystal(g, s, opt, t, u)
                PieceKind.DARK -> drawDark(s, opt, t, u)
            }
        }
    }
}

internal fun roundRect(
    l: Float,
    t: Float,
    w: Float,
    h: Float,
    r: Float,
) = Path().apply { addRoundRect(RoundRect(l, t, l + w, t + h, CornerRadius(r, r))) }

private fun hexPath(r: Float): Path =
    Path().apply {
        for (k in 0 until 6) {
            val a = k * TAU / 6 - (PI / 2).toFloat()
            val px = cos(a) * r
            val py = sin(a) * r
            if (k == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }

/** Halo doux sous une pièce mobile. */
private fun DrawScope.baseGlow(
    s: Float,
    alpha: Float,
) {
    drawCircle(
        Brush.radialGradient(listOf(rgba(190, 170, 255, alpha), rgba(190, 170, 255, 0f)), Offset.Zero, s * .42f),
        radius = s * .42f,
        center = Offset.Zero,
    )
}

private fun DrawScope.drawWall(
    s: Float,
    u: Float,
) {
    val p = s * .06f
    val w = s - p * 2
    val path = roundRect(-w / 2, -w / 2, w, w, s * .14f)
    drawPath(path, Brush.verticalGradient(listOf(Color(0xFF251D42), Color(0xFF0E0A1D)), -w / 2, w / 2))
    drawPath(path, rgba(160, 130, 255, .16f), style = Stroke(u))
    drawLine(white(.12f), Offset(-w / 2 + s * .16f, -w / 2 + 1.5f * u), Offset(w / 2 - s * .16f, -w / 2 + 1.5f * u), u)
    val facets =
        Path().apply {
            moveTo(-w / 2 + s * .2f, w / 2 - s * .15f)
            lineTo(0f, -w * .05f)
            lineTo(w / 2 - s * .12f, w / 3)
        }
    drawPath(facets, rgba(140, 110, 230, .07f), style = Stroke(u))
}

@Suppress("LongParameterList")
private fun DrawScope.drawSource(
    g: PieceLook,
    x: Float,
    s: Float,
    t: Float,
    u: Float,
    marks: Boolean,
) {
    val col = g.c ?: 7
    rotateRad(g.angle, Offset.Zero) {
        val nozzle = roundRect(s * .12f, -s * .1f, s * .34f, s * .2f, s * .05f)
        drawPath(
            nozzle,
            Brush.verticalGradient(
                0f to Color(0xFF8C86A8),
                .5f to Color(0xFFE8E4FF),
                1f to Color(0xFF56506E),
                startY = -s * .11f,
                endY =
                    s * .11f,
            ),
        )
        drawRect(RayColors.of(col, .9f), Offset(s * .42f, -s * .06f), Size(s * .04f, s * .12f))
    }
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFF5A5280), Color(0xFF16122A)), Offset(-s * .08f, -s * .1f), s * .4f),
        radius = s * .3f,
        center = Offset.Zero,
    )
    drawCircle(rgba(220, 210, 255, .35f), s * .3f, Offset.Zero, style = Stroke(1.5f * u))
    val pu = .75f + .25f * sin(t * 3 + x * .01f / u)
    drawCircle(
        Brush.radialGradient(
            0f to RayColors.of(col, .95f * pu),
            .35f to RayColors.of(col, .5f * pu),
            1f to RayColors.of(col, 0f),
            center = Offset.Zero,
            radius = s * .42f,
        ),
        radius = s * .42f,
        center = Offset.Zero,
        blendMode = BlendMode.Plus,
    )
    drawCircle(white(.85f), s * .06f, Offset.Zero, blendMode = BlendMode.Plus)
    drawCircle(
        RayColors.of(col, .35f),
        s * .24f,
        Offset.Zero,
        style = Stroke(u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * .05f, s * .07f), t * 12 * u)),
    )
    if (marks) drawColorMarks(col, 0f, 0f, s * MARK_SIZE)
}

@Suppress("LongParameterList")
private fun DrawScope.drawMirror(
    g: PieceLook,
    s: Float,
    opt: PieceOpts,
    t: Float,
    u: Float,
) {
    if (opt.ring) {
        drawCircle(
            rgba(200, 190, 255, .22f),
            s * .43f,
            Offset.Zero,
            style = Stroke(1.2f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * u, 5 * u))),
        )
        for (k in 0..1) {
            val aa = k * PI.toFloat() + t * .25f
            drawCircle(rgba(200, 190, 255, .35f), 1.8f * u, Offset(cos(aa) * s * .43f, sin(aa) * s * .43f))
        }
    }
    if (opt.base) baseGlow(s, .13f)
    rotateRad(g.angle, Offset.Zero) {
        val lh = s * .42f
        val th = s * (if (g.kind == PieceKind.MIR) .065f else .055f)
        val bar = roundRect(-lh, -th, lh * 2, th * 2, th)
        if (g.kind == PieceKind.MIR) {
            drawPath(
                bar,
                Brush.verticalGradient(
                    0f to Color(0xFF59607A),
                    .42f to Color.White,
                    .6f to Color(0xFFC9D0EA),
                    1f to Color(0xFF4B5068),
                    startY = -th,
                    endY = th,
                ),
            )
            drawPath(bar, white(.55f), style = Stroke(u))
            drawCircle(Color(0xFF2B2640), s * .045f, Offset.Zero)
            drawCircle(white(.5f), s * .045f, Offset.Zero, style = Stroke(u))
        } else {
            drawPath(
                bar,
                Brush.verticalGradient(
                    0f to rgba(120, 230, 255, .25f),
                    .5f to rgba(220, 250, 255, .75f),
                    1f to rgba(120, 200, 255, .25f),
                    startY = -th,
                    endY = th,
                ),
            )
            drawPath(bar, rgba(190, 245, 255, .8f), style = Stroke(u))
            drawLine(
                white(.9f),
                Offset(-lh + 3 * u, 0f),
                Offset(lh - 3 * u, 0f),
                u,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * .04f, s * .035f)),
            )
            // Losange central : le séparateur se distingue du miroir par sa forme, pas par sa seule teinte.
            val d = s * SPLITTER_DIAMOND
            val diamond =
                Path().apply {
                    moveTo(0f, -d)
                    lineTo(d, 0f)
                    lineTo(0f, d)
                    lineTo(-d, 0f)
                    close()
                }
            drawPath(diamond, Color(0xFF123048))
            drawPath(diamond, rgba(190, 245, 255, .95f), style = Stroke(u * 1.5f))
        }
    }
}

private val PRISM_RAYS = arrayOf(1 to -1f, 2 to 0f, 4 to 1f)

private fun DrawScope.drawPrism(
    g: PieceLook,
    s: Float,
    opt: PieceOpts,
    u: Float,
) {
    if (opt.base) baseGlow(s, .13f)
    rotateRad(g.angle, Offset.Zero) {
        val ax = s * .33f
        val bx = -s * .25f
        val by = s * .31f
        val tri =
            Path().apply {
                moveTo(ax, 0f)
                lineTo(bx, -by)
                lineTo(bx, by)
                close()
            }
        drawPath(
            tri,
            Brush.linearGradient(
                0f to white(.35f),
                .5f to rgba(170, 190, 255, .14f),
                1f to white(.28f),
                start = Offset(bx, -by),
                end = Offset(ax, by),
            ),
        )
        drawPath(tri, white(.85f), style = Stroke(1.4f * u, join = StrokeJoin.Round))
        for ((cc, k) in PRISM_RAYS) {
            drawLine(
                RayColors.of(cc, .75f),
                Offset(bx + s * .08f, 0f),
                Offset(ax - s * .08f, k * s * .11f),
                2 * u,
                blendMode = BlendMode.Plus,
            )
        }
        drawCircle(white(.7f), s * .03f, Offset(bx - s * .06f, 0f))
    }
}

private fun DrawScope.drawFilter(
    g: PieceLook,
    s: Float,
    opt: PieceOpts,
    u: Float,
) {
    val col = g.c ?: 7
    if (opt.base) baseGlow(s, .1f)
    val w = s * .5f
    val box = roundRect(-w / 2, -w / 2, w, w, s * .09f)
    drawPath(box, RayColors.of(col, .28f))
    drawPath(box, RayColors.of(col, .95f), style = Stroke(2 * u))
    clipPath(box) {
        val shine =
            Path().apply {
                moveTo(-w / 2, w * .1f)
                lineTo(w * .1f, -w / 2)
                lineTo(w * .32f, -w / 2)
                lineTo(-w / 2, w * .32f)
                close()
            }
        drawPath(shine, white(.22f))
    }
    drawRect(
        Brush.radialGradient(listOf(RayColors.of(col, .25f), RayColors.of(col, 0f)), Offset.Zero, s * .4f),
        Offset(-s / 2, -s / 2),
        Size(s, s),
        blendMode = BlendMode.Plus,
    )
    if (opt.marks) drawColorMarks(col, 0f, 0f, s * MARK_SIZE)
}

@Suppress("LongParameterList")
private fun DrawScope.drawCrystal(
    g: PieceLook,
    s: Float,
    opt: PieceOpts,
    t: Float,
    u: Float,
) {
    val lit = opt.lit
    val r = s * .3f
    val col = g.c ?: 7
    val rot = t * .15f
    if (lit > 0f && !opt.noGlow) {
        drawCircle(
            Brush.radialGradient(
                0f to RayColors.of(col, .55f * lit),
                .3f to RayColors.of(col, .18f * lit),
                1f to RayColors.of(col, 0f),
                center = Offset.Zero,
                radius = s * 1.1f,
            ),
            radius = s * 1.1f,
            center = Offset.Zero,
            blendMode = BlendMode.Plus,
        )
        for (k in 0 until 6) {
            val a = rot * 2 + k * TAU / 6
            drawLine(
                RayColors.of(col, .22f * lit),
                Offset(cos(a) * r * 1.2f, sin(a) * r * 1.2f),
                Offset(cos(a) * s * .62f, sin(a) * s * .62f),
                1.5f * u,
                blendMode = BlendMode.Plus,
            )
        }
    }
    val hex = hexPath(r)
    drawPath(
        hex,
        Brush.linearGradient(
            listOf(RayColors.of(col, .35f + .6f * lit), RayColors.of(col, .08f + .5f * lit)),
            Offset(-r, -r),
            Offset(r, r),
        ),
    )
    drawPath(hex, RayColors.of(col, .55f + .45f * lit), style = Stroke(1.6f * u))
    val facet = white(.12f + .35f * lit)
    drawPath(hexPath(r * .5f), facet, style = Stroke(u))
    for (k in 0 until 6) {
        val a = k * TAU / 6 - (PI / 2).toFloat()
        drawLine(facet, Offset(cos(a) * r * .5f, sin(a) * r * .5f), Offset(cos(a) * r, sin(a) * r), u)
    }
    if (opt.got != 0 && !opt.ok) {
        drawCircle(
            Brush.radialGradient(listOf(RayColors.of(opt.got, .8f), RayColors.of(opt.got, 0f)), Offset.Zero, r * .6f),
            radius = r * .6f,
            center = Offset.Zero,
            blendMode = BlendMode.Plus,
        )
    }
    if (opt.marks) {
        drawColorMarks(col, 0f, 0f, s * MARK_SIZE)
    } else if (lit > .5f) {
        drawCircle(white(.85f * lit), r * .16f, Offset.Zero)
    }
}

private fun DrawScope.drawDark(
    s: Float,
    opt: PieceOpts,
    t: Float,
    u: Float,
) {
    val hit = opt.got != 0
    val r = s * .3f
    if (hit) {
        val p = .6f + .4f * sin(t * 14)
        drawCircle(
            Brush.radialGradient(listOf(rgba(255, 40, 70, .5f * p), rgba(255, 40, 70, 0f)), Offset.Zero, s * .8f),
            radius = s * .8f,
            center = Offset.Zero,
            blendMode = BlendMode.Plus,
        )
    }
    translate(if (hit) sin(t * 50) * 1.2f * u else 0f, 0f) {
        val gem =
            Path().apply {
                moveTo(0f, -r * 1.15f)
                lineTo(r * .85f, 0f)
                lineTo(0f, r * 1.15f)
                lineTo(-r * .85f, 0f)
                close()
            }
        drawPath(gem, Brush.linearGradient(listOf(Color(0xFF2A2140), Color(0xFF050308)), Offset(-r, -r), Offset(r, r)))
        drawPath(gem, if (hit) rgba(255, 80, 110, .95f) else rgba(170, 120, 255, .55f), style = Stroke(1.6f * u))
        val cross = rgba(200, 170, 255, .18f)
        drawLine(cross, Offset(0f, -r * 1.15f), Offset(0f, r * 1.15f), u)
        drawLine(cross, Offset(-r * .85f, 0f), Offset(r * .85f, 0f), u)
        if (!hit) drawCircle(rgba(200, 170, 255, .5f * (.5f + .5f * sin(t * 1.3f))), 1.6f * u, Offset.Zero)
    }
}
