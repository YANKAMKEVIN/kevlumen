package dev.kevin.kevlumen.ui.board

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.PieceKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Angle d'affichage d'une pièce dans une orientation donnée (src/view/anim.ts). */
fun angleFor(
    kind: PieceKind,
    o: Int?,
    d: Int? = null,
): Float =
    when (kind) {
        PieceKind.MIR, PieceKind.SPL -> if ((o ?: 0) != 0) QUARTER_PI else -QUARTER_PI
        PieceKind.PRI -> (o ?: 0) * HALF_PI
        PieceKind.SRC -> (d ?: 0) * HALF_PI
        else -> 0f
    }

/**
 * Nouvel angle visé quand l'orientation change : l'angle équivalent le plus proche de l'ancien, en
 * avançant (sens horaire) en cas d'égalité. Un miroir retourné d'un demi-tour est identique.
 */
fun nextTarget(
    prev: Float,
    cell: Cell,
): Float {
    val p = if (cell.kind == PieceKind.MIR || cell.kind == PieceKind.SPL) PI.toFloat() else (2 * PI).toFloat()
    val base = angleFor(cell.kind, cell.o, cell.d)
    var best = base + ((prev - base) / p).roundToInt() * p
    for (cand in floatArrayOf(best - p, best + p)) {
        val dc = abs(cand - prev)
        val db = abs(best - prev)
        if (dc < db - EPS || (abs(dc - db) <= EPS && cand > best)) best = cand
    }
    return best
}

/**
 * Animations des pièces du plateau, case par case : angle affiché qui rejoint l'angle visé, rebond
 * (échelle 1 + pop) et éclat des cristaux. Le moteur ne connaît que l'orientation.
 */
class PieceAnims {
    var angle = FloatArray(0)
        private set
    private var target = FloatArray(0)
    var pop = FloatArray(0)
        private set
    var light = FloatArray(0)
        private set
    private var kinds = arrayOfNulls<PieceKind>(0)
    private var orients = IntArray(0)

    /** Suit le plateau : une nouvelle pièce part de son angle, une pièce tournée vise le suivant. */
    fun sync(grid: List<Cell?>) {
        if (angle.size != grid.size) {
            angle = FloatArray(grid.size)
            target = FloatArray(grid.size)
            pop = FloatArray(grid.size)
            light = FloatArray(grid.size)
            kinds = arrayOfNulls(grid.size)
            orients = IntArray(grid.size)
        }
        for (i in grid.indices) {
            val g = grid[i]
            if (g == null) {
                kinds[i] = null
                continue
            }
            val o = g.o ?: 0
            if (kinds[i] != g.kind) {
                angle[i] = angleFor(g.kind, g.o, g.d)
                target[i] = angle[i]
                pop[i] = 0f
                light[i] = 0f
                kinds[i] = g.kind
            } else if (orients[i] != o) {
                target[i] = nextTarget(target[i], g)
            }
            orients[i] = o
        }
    }

    /** Pièce rendue par une annulation : elle réapparaît avec un rebond. */
    fun popIn(
        i: Int,
        cell: Cell?,
    ) {
        if (cell == null || i !in angle.indices) return
        angle[i] = angleFor(cell.kind, cell.o, cell.d)
        target[i] = angle[i]
        pop[i] = 1f
        kinds[i] = cell.kind
        orients[i] = cell.o ?: 0
    }

    /** Petit recul quand on touche une pièce qui ne tourne pas. */
    fun bump(i: Int) {
        if (i in pop.indices) pop[i] = BUMP
    }

    fun flash(i: Int) {
        if (i in pop.indices) pop[i] = FLASH
    }

    /** Avance les animations de [dt] secondes ; [lit] : éclat visé de chaque cristal. */
    fun step(
        dt: Float,
        lit: (Int) -> Float,
    ) {
        for (i in angle.indices) {
            if (kinds[i] == null) continue
            angle[i] += (target[i] - angle[i]) * min(1f, dt * TURN_RATE)
            pop[i] += (0f - pop[i]) * min(1f, dt * POP_RATE)
            light[i] += (lit(i) - light[i]) * min(1f, dt * LIGHT_RATE)
        }
    }

    private companion object {
        const val BUMP = -0.15f
        const val FLASH = 0.25f
        const val TURN_RATE = 14f
        const val POP_RATE = 10f
        const val LIGHT_RATE = 6f
    }
}

private const val QUARTER_PI = (PI / 4).toFloat()
private const val HALF_PI = (PI / 2).toFloat()
private const val EPS = 1e-6f
