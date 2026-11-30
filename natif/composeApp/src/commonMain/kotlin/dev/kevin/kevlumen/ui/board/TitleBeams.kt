package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/** Rayons décoratifs de l'écran titre (src/view/title.ts) : des traits de lumière qui se dessinent et s'effacent. */
class TitleBeams(
    private val random: Random = Random.Default,
) {
    private class Beam(
        val xs: FloatArray,
        val ys: FloatArray,
        val c: Int,
        val life: Float,
    ) {
        var t = 0f
    }

    private val beams = ArrayList<Beam>()
    private val path = Path()

    /** Avance de [dt] secondes ; [spawn] : de nouveaux rayons peuvent naître (pas en effets réduits). */
    fun step(
        dt: Float,
        vw: Float,
        vh: Float,
        spawn: Boolean,
    ) {
        if (spawn && beams.size < MAX_BEAMS && random.nextFloat() < dt * RATE) beams += newBeam(vw, vh)
        beams.forEach { it.t += dt }
        beams.removeAll { it.t > it.life }
    }

    private fun newBeam(
        vw: Float,
        vh: Float,
    ): Beam {
        val c = COLORS[random.nextInt(COLORS.size)]
        val xs = FloatArray(POINTS)
        val ys = FloatArray(POINTS)
        var x = if (random.nextFloat() < .5f) -.05f else 1.05f
        var y = random.nextFloat()
        var d = if (x < 0) 0 else 2
        xs[0] = x
        ys[0] = y
        for (k in 1 until POINTS) {
            val l2 = .15f + random.nextFloat() * .45f
            x += DX[d] * l2 * (vh / vw)
            y += DY[d] * l2
            xs[k] = x
            ys[k] = y
            d = (d + if (random.nextFloat() < .5f) 1 else 3) % 4
        }
        return Beam(xs, ys, c, 9 + random.nextFloat() * 5)
    }

    fun DrawScope.drawBeams(u: Float) {
        val vw = size.width
        val vh = size.height
        for (b in beams) {
            val fade = min(min(1f, b.t / 1.5f), (b.life - b.t) / 2)
            val grow = min(1f, b.t / 3)
            var total = 0f
            for (i in 1 until POINTS) total += hypot((b.xs[i] - b.xs[i - 1]) * vw, (b.ys[i] - b.ys[i - 1]) * vh)
            path.reset()
            path.moveTo(b.xs[0] * vw, b.ys[0] * vh)
            var rem = total * grow
            var i = 1
            while (i < POINTS && rem > 0) {
                val l = hypot((b.xs[i] - b.xs[i - 1]) * vw, (b.ys[i] - b.ys[i - 1]) * vh)
                val f = min(1f, rem / l)
                path.lineTo((b.xs[i - 1] + (b.xs[i] - b.xs[i - 1]) * f) * vw, (b.ys[i - 1] + (b.ys[i] - b.ys[i - 1]) * f) * vh)
                rem -= l
                i++
            }
            for ((w, a) in PASSES) {
                drawPath(
                    path,
                    RayColors.of(b.c, a * fade),
                    style = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }

    private companion object {
        const val MAX_BEAMS = 5
        const val RATE = 1.2f
        const val POINTS = 6
        val COLORS = intArrayOf(1, 2, 4, 3, 5, 6, 7)
        val DX = floatArrayOf(1f, 0f, -1f, 0f)
        val DY = floatArrayOf(0f, 1f, 0f, -1f)
        val PASSES = arrayOf(26f to .03f, 12f to .07f, 5f to .18f, 1.6f to .6f)
    }
}
