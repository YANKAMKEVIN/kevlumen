package dev.kevin.kevlumen.domain.solver

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.rules.Optics

/** Résultat d'une simulation du solveur. */
internal class Probe(
    val win: Boolean,
    val doomed: Boolean,
    val frontier: Int,
)

/**
 * Plateau compact du solveur : sorte, orientation et couleur de chaque case dans des tableaux,
 * tampons réutilisés d'une simulation à l'autre (aucune allocation pendant la recherche).
 */
internal class CompactBoard(
    private val w: Int,
    private val h: Int,
    grid: List<Cell?>,
) {
    private val n = w * h
    val kind = IntArray(n)
    val ori = IntArray(n)
    val col = IntArray(n)

    /** Cases déclarées vides pour toujours. */
    val empty = IntArray(n)
    private val seenStamp = IntArray(n * 4 * 8 * 2)
    private val cellStamp = IntArray(n)
    private val hits = IntArray(n)
    private val dist = IntArray(n)
    private val q = IntArray(Solver.MAX_QUEUE * 5)
    private val rayDist = IntArray(Solver.MAX_QUEUE)
    private var stamp = 0

    init {
        for (i in 0 until n) {
            val g = grid[i]
            kind[i] = if (g == null) EMPTY else code(g.kind)
            ori[i] = g?.o ?: 0
            col[i] = g?.c ?: 0
        }
    }

    /**
     * Une simulation (mêmes règles que la propagation) qui dit en un passage : gagné ?, condamné ?, et
     * quelle case vide éclairée non décidée est la plus proche (sign = 1) ou la plus lointaine (sign = -1)
     * d'une source (-1 s'il n'y en a pas). Un rayon est « définitif » quand toutes les cases traversées
     * depuis sa source sont décidées ; s'il touche un cristal d'ombre ou apporte une couleur en trop à un
     * cristal, la branche est condamnée.
     */
    @Suppress("CyclomaticComplexMethod", "LongMethod", "NestedBlockDepth", "LoopWithTooManyJumpStatements")
    fun probe(sign: Int): Probe {
        val st = ++stamp
        var head = 0
        var tail = 0
        var doomedRay = false
        var best = -1
        var bestD = Long.MAX_VALUE
        for (i in 0 until n) {
            if (kind[i] == SRC && tail < Solver.MAX_QUEUE) {
                val o = tail * 5
                q[o] = i % w
                q[o + 1] = i / w
                q[o + 2] = ori[i]
                q[o + 3] = col[i]
                q[o + 4] = 1
                rayDist[tail] = 0
                tail++
            }
        }
        while (head < tail) {
            val o = head * 5
            head++
            var x = q[o]
            var y = q[o + 1]
            val d = q[o + 2]
            val c = q[o + 3]
            var perm = q[o + 4] == 1
            var dist = rayDist[head - 1]

            fun push(
                nd: Int,
                nc: Int,
            ) {
                if (tail >= Solver.MAX_QUEUE) return
                val p = tail * 5
                q[p] = x
                q[p + 1] = y
                q[p + 2] = nd
                q[p + 3] = nc
                q[p + 4] = if (perm) 1 else 0
                tail++
                rayDist[tail - 1] = dist
            }
            while (true) {
                x += Optics.DX[d]
                y += Optics.DY[d]
                dist++
                if (x < 0 || y < 0 || x >= w || y >= h) break
                val i = y * w + x
                val k = ((i * 4 + d) * 8 + c) * 2 + (if (perm) 1 else 0)
                if (seenStamp[k] == st) break
                seenStamp[k] = st
                if (cellStamp[i] != st) {
                    cellStamp[i] = st
                    hits[i] = 0
                    this.dist[i] = dist
                } else if (dist < this.dist[i]) {
                    this.dist[i] = dist
                }
                val g = kind[i]
                if (g == EMPTY) {
                    if (empty[i] == 0) {
                        perm = false
                        val v = sign.toLong() * this.dist[i]
                        if (v < bestD || (v == bestD && i < best)) {
                            bestD = v
                            best = i
                        }
                    }
                    continue
                }
                if (g == WALL || g == SRC) break
                if (g == CRYS || g == DARK) {
                    hits[i] = hits[i] or c
                    if (perm && (g == DARK || (c and col[i].inv()) != 0)) doomedRay = true
                    break
                }
                val oo = ori[i]
                when (g) {
                    MIR -> push(Optics.MIR[oo][d], c)
                    SPL -> {
                        push(d, c)
                        push(Optics.MIR[oo][d], c)
                    }
                    FLT -> {
                        val nc = c and col[i]
                        if (nc != 0) push(d, nc)
                    }
                    PRI ->
                        if (d == oo) {
                            if (c and Optics.RED != 0) push((d + 3) % 4, Optics.RED)
                            if (c and Optics.GREEN != 0) push(d, Optics.GREEN)
                            if (c and Optics.BLUE != 0) push((d + 1) % 4, Optics.BLUE)
                        }
                }
                break
            }
        }
        var win = true
        var i = 0
        while (i < n && win) {
            val g = kind[i]
            if (g == CRYS || g == DARK) {
                val got = if (cellStamp[i] == st) hits[i] else 0
                if (if (g == CRYS) got != col[i] else got != 0) win = false
            }
            i++
        }
        return Probe(win, doomedRay, best)
    }

    companion object {
        const val EMPTY = 0
        const val WALL = 1
        const val SRC = 2
        const val CRYS = 3
        const val DARK = 4
        const val MIR = 5
        const val SPL = 6
        const val FLT = 7
        const val PRI = 8

        fun code(kind: PieceKind): Int =
            when (kind) {
                PieceKind.WALL -> WALL
                PieceKind.SRC -> SRC
                PieceKind.CRYS -> CRYS
                PieceKind.DARK -> DARK
                PieceKind.MIR -> MIR
                PieceKind.SPL -> SPL
                PieceKind.FLT -> FLT
                PieceKind.PRI -> PRI
            }
    }
}
