package dev.kevin.kevlumen.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Éclats et étincelles (src/view/particles.ts), dans des tableaux réutilisés : aucune allocation par
 * image, et un plafond pour les petits téléphones. Effets réduits : quatre fois moins d'éclats.
 */
class Particles(
    private val random: Random = Random.Default,
) {
    private var count = 0
    private val x = FloatArray(MAX)
    private val y = FloatArray(MAX)
    private val vx = FloatArray(MAX)
    private val vy = FloatArray(MAX)
    private val life = FloatArray(MAX)
    private val max = FloatArray(MAX)
    private val col = IntArray(MAX)
    private val r = FloatArray(MAX)

    var reduced = false

    val size: Int get() = count

    /** Fait jaillir [n] éclats de couleur [c] depuis ([px], [py]) ; [u] : taille d'un point d'écran en px. */
    @Suppress("LongParameterList")
    fun burst(
        px: Float,
        py: Float,
        c: Int,
        n: Int,
        sp: Float = 1f,
        u: Float = 1f,
    ) {
        val k = if (reduced) maxOf(1, ceil(n / REDUCE).toInt()) else n
        repeat(k) {
            val a = random.nextFloat() * TAU
            val v = (20 + random.nextFloat() * 90) * sp * u
            spawn(px, py, cos(a) * v, sin(a) * v, .6f + random.nextFloat() * .8f, c, (1 + random.nextFloat() * 2.2f) * u)
        }
    }

    /** Étincelle qui monte autour d'un cristal allumé. */
    fun sparkle(
        px: Float,
        py: Float,
        radius: Float,
        c: Int,
        u: Float,
    ) {
        val a = random.nextFloat() * TAU
        spawn(
            px + cos(a) * radius,
            py + sin(a) * radius,
            cos(a) * 18 * u,
            (sin(a) * 18 - 14) * u,
            1 + random.nextFloat(),
            c,
            (1 + random.nextFloat() * 1.4f) * u,
        )
    }

    @Suppress("LongParameterList")
    fun spawn(
        px: Float,
        py: Float,
        pvx: Float,
        pvy: Float,
        pmax: Float,
        c: Int,
        pr: Float,
    ) {
        if (count >= MAX) return
        x[count] = px
        y[count] = py
        vx[count] = pvx
        vy[count] = pvy
        life[count] = 0f
        max[count] = pmax
        col[count] = c
        r[count] = pr
        count++
    }

    fun clear() {
        count = 0
    }

    /** Avance et dessine les particules. */
    fun DrawScope.drawParticles(dt: Float) {
        var k = count - 1
        while (k >= 0) {
            life[k] += dt
            if (life[k] > max[k]) {
                removeAt(k)
            } else {
                x[k] += vx[k] * dt
                y[k] += vy[k] * dt
                vx[k] *= 1 - dt * DRAG
                vy[k] *= 1 - dt * DRAG
                val a = 1 - life[k] / max[k]
                val rr = r[k] * (1 + a)
                glow(GlowSprites.get(col[k], .9f, .6f, .3f), x[k], y[k], rr * 3, a)
            }
            k--
        }
    }

    private fun removeAt(k: Int) {
        val last = count - 1
        x[k] = x[last]
        y[k] = y[last]
        vx[k] = vx[last]
        vy[k] = vy[last]
        life[k] = life[last]
        max[k] = max[last]
        col[k] = col[last]
        r[k] = r[last]
        count--
    }

    companion object {
        /** Nombre maximal de particules vivantes. */
        const val MAX = 600
        private const val TAU = (2 * PI).toFloat()
        private const val DRAG = 1.8f
        private const val REDUCE = 4f
    }
}

/** Poussières lumineuses qui montent doucement dans tout l'écran (absentes en effets réduits). */
class Motes(
    random: Random = Random(MOTES_SEED),
) {
    private val rnd = random
    private val x = FloatArray(COUNT) { rnd.nextFloat() }
    private val y = FloatArray(COUNT) { rnd.nextFloat() }
    private val v = FloatArray(COUNT) { .004f + rnd.nextFloat() * .01f }
    private val r = FloatArray(COUNT) { rnd.nextFloat() * 1.6f + .4f }
    private val p = FloatArray(COUNT) { rnd.nextFloat() * TAU }
    private val c = IntArray(COUNT) { COLORS[it % COLORS.size] }

    @Suppress("LongParameterList")
    fun DrawScope.drawMotes(
        dt: Float,
        t: Float,
        vw: Float,
        vh: Float,
        u: Float,
    ) {
        for (i in 0 until COUNT) {
            y[i] -= v[i] * dt
            x[i] += sin(t * .3f + p[i]) * .0004f
            if (y[i] < -.02f) {
                y[i] = 1.02f
                x[i] = rnd.nextFloat()
            }
            val a = .25f + .2f * sin(t * 1.5f + p[i])
            drawCircle(RayColors.of(c[i], a * .5f), r[i] * u, Offset(x[i] * vw, y[i] * vh), blendMode = BlendMode.Plus)
        }
    }

    private companion object {
        const val COUNT = 46
        const val MOTES_SEED = 46
        const val TAU = (2 * PI).toFloat()
        val COLORS = intArrayOf(1, 2, 4, 7, 6, 5)
    }
}
