package dev.kevin.kevlumen.domain.rules

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Segment
import dev.kevin.kevlumen.domain.model.Trace

/**
 * Propagation de la lumière et condition de victoire (portage exact de src/engine/sim.ts).
 * Une [Grid] est le plateau, case par case (ligne après ligne), `null` pour une case vide.
 */
typealias Grid = List<Cell?>

object Optics {
    val DX = intArrayOf(1, 0, -1, 0)
    val DY = intArrayOf(0, 1, 0, -1)

    /** Direction de sortie d'un miroir selon son orientation (« / » puis « \ ») et la direction d'entrée. */
    val MIR = arrayOf(intArrayOf(3, 2, 1, 0), intArrayOf(1, 0, 3, 2))

    /** Garde-fou contre les boucles de rayons (en nombre de rayons traités). */
    const val MAX_RAYS = 4000

    private class Ray(
        val x: Int,
        val y: Int,
        val d: Int,
        val c: Int,
        val dist: Int,
    )

    /** Trace tous les rayons partant des sources du plateau [w] × [h]. */
    fun trace(
        w: Int,
        h: Int,
        grid: Grid,
    ): Trace = Tracer(w, h, grid).run()

    private class Tracer(
        val w: Int,
        val h: Int,
        val grid: Grid,
    ) {
        val seen = HashSet<Int>()
        val segs = ArrayList<Segment>()
        val hits = LinkedHashMap<Int, Int>()
        val lit = LinkedHashSet<Int>()
        val arrival = LinkedHashMap<Int, Int>()
        val queue = ArrayDeque<Ray>()

        fun run(): Trace {
            for (i in 0 until w * h) {
                val g = grid[i]
                if (g != null && g.kind == PieceKind.SRC) queue.addLast(Ray(i % w, i / w, g.d ?: 0, g.c ?: 0, 0))
            }
            var guard = 0
            while (queue.isNotEmpty() && guard++ < MAX_RAYS) follow(queue.removeFirst())
            return Trace(segs, hits, lit, arrival)
        }

        private fun seg(
            sx: Int,
            sy: Int,
            x: Double,
            y: Double,
            c: Int,
            sd: Int,
            dist: Double,
        ) {
            segs.add(Segment(sx.toDouble(), sy.toDouble(), x, y, c, sd.toDouble(), dist))
        }

        @Suppress("CyclomaticComplexMethod", "LoopWithTooManyJumpStatements")
        private fun follow(ray: Ray) {
            var x = ray.x
            var y = ray.y
            var dist = ray.dist
            val d = ray.d
            val c = ray.c
            while (true) {
                x += DX[d]
                y += DY[d]
                dist++
                if (x < 0 || y < 0 || x >= w || y >= h) {
                    seg(ray.x, ray.y, x - DX[d] * HALF, y - DY[d] * HALF, c, ray.dist, dist - HALF)
                    return
                }
                val i = y * w + x
                val k = (i * 4 + d) * 8 + c
                if (!seen.add(k)) {
                    seg(ray.x, ray.y, x.toDouble(), y.toDouble(), c, ray.dist, dist.toDouble())
                    return
                }
                lit.add(i)
                val g = grid[i] ?: continue
                if (g.kind == PieceKind.WALL || g.kind == PieceKind.SRC) {
                    seg(ray.x, ray.y, x - DX[d] * HALF, y - DY[d] * HALF, c, ray.dist, dist - HALF)
                    return
                }
                seg(ray.x, ray.y, x.toDouble(), y.toDouble(), c, ray.dist, dist.toDouble())
                interact(g, x, y, d, c, dist, i)
                return
            }
        }

        private fun interact(
            g: Cell,
            x: Int,
            y: Int,
            d: Int,
            c: Int,
            dist: Int,
            i: Int,
        ) {
            val o = g.o ?: 0
            when (g.kind) {
                PieceKind.CRYS, PieceKind.DARK -> {
                    hits[i] = (hits[i] ?: 0) or c
                    val prev = arrival[i]
                    if (prev == null || prev > dist) arrival[i] = dist
                }
                PieceKind.MIR -> queue.addLast(Ray(x, y, MIR[o][d], c, dist))
                PieceKind.SPL -> {
                    queue.addLast(Ray(x, y, d, c, dist))
                    queue.addLast(Ray(x, y, MIR[o][d], c, dist))
                }
                PieceKind.FLT -> {
                    val nc = c and (g.c ?: 0)
                    if (nc != 0) queue.addLast(Ray(x, y, d, nc, dist))
                }
                PieceKind.PRI ->
                    if (d == o) {
                        if (c and RED != 0) queue.addLast(Ray(x, y, (d + 3) % 4, RED, dist))
                        if (c and GREEN != 0) queue.addLast(Ray(x, y, d, GREEN, dist))
                        if (c and BLUE != 0) queue.addLast(Ray(x, y, (d + 1) % 4, BLUE, dist))
                    }
                PieceKind.WALL, PieceKind.SRC -> Unit
            }
        }
    }

    /** Gagné : chaque cristal reçoit exactement sa couleur, chaque cristal d'ombre reste dans le noir. */
    fun isWin(
        grid: Grid,
        trace: Trace,
    ): Boolean {
        for (i in grid.indices) {
            val g = grid[i] ?: continue
            val got = trace.hits[i] ?: 0
            if (g.kind == PieceKind.CRYS && got != g.c) return false
            if (g.kind == PieceKind.DARK && got != 0) return false
        }
        return true
    }

    /** Nombre de couleurs primaires dans [c]. */
    fun bits(c: Int): Int = (c and 1) + ((c shr 1) and 1) + ((c shr 2) and 1)

    /** Direction du rayon le plus riche qui entre dans la case [i] (-1 si aucun) : sert à orienter un prisme. */
    @Suppress("CyclomaticComplexMethod")
    fun incomingDir(
        w: Int,
        trace: Trace,
        i: Int,
    ): Int {
        val x = (i % w).toDouble()
        val y = (i / w).toDouble()
        var best = -1
        var bc = 0
        for (s in trace.segments) {
            val dir =
                when {
                    s.x0 == s.x1 && s.x0 == x ->
                        when {
                            y > s.y0 && y <= s.y1 -> 1
                            y < s.y0 && y >= s.y1 -> 3
                            else -> -1
                        }
                    s.y0 == s.y1 && s.y0 == y ->
                        when {
                            x > s.x0 && x <= s.x1 -> 0
                            x < s.x0 && x >= s.x1 -> 2
                            else -> -1
                        }
                    else -> -1
                }
            if (dir >= 0 && bits(s.color) > bc) {
                bc = bits(s.color)
                best = dir
            }
        }
        return best
    }

    const val RED = 1
    const val GREEN = 2
    const val BLUE = 4
    const val WHITE = 7
    private const val HALF = 0.5
}
