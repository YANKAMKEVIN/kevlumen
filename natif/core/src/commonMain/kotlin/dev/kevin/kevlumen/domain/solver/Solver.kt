package dev.kevin.kevlumen.domain.solver

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.Level
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.SolStep
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.rules.Optics
import dev.kevin.kevlumen.domain.rules.startGrid

/** Ordre dans lequel on décide les cases éclairées : la plus proche d'une source, ou la plus lointaine. */
enum class Strategy { NEAR, FAR }

/** Une solution : pièces de la réserve à poser, orientation des pièces fixes orientables. */
data class Solution(
    val place: List<SolStep>,
    val rotate: List<SolStep>,
)

data class SolveResult(
    val solution: Solution?,
    val nodes: Int,
    val aborted: Boolean,
)

/**
 * Solveur (portage exact de src/engine/solver.ts) : cherche, sans connaître la solution enregistrée,
 * une façon de résoudre un niveau, par la « frontière de lumière ». Il prouve en test que chaque
 * niveau a une solution, avec le même nombre d'états visités que la version web.
 */
object Solver {
    /** Nombre maximal de rayons suivis par simulation (même garde-fou que la propagation). */
    internal const val MAX_QUEUE = 8000

    fun solve(
        level: Level,
        maxNodes: Int = 2_000_000,
        strategy: Strategy = Strategy.NEAR,
    ): SolveResult = Search(level, maxNodes, if (strategy == Strategy.FAR) -1 else 1).run()

    /** Essaie les deux stratégies avec un budget qui double à chaque tour, jusqu'à [totalNodes]. */
    fun solveAny(
        level: Level,
        totalNodes: Int = 4_000_000,
    ): SolveResult {
        var used = 0
        var budget = 50_000
        while (used < totalNodes) {
            for (strategy in Strategy.entries) {
                val r = solve(level, minOf(budget, totalNodes - used), strategy)
                used += r.nodes
                if (r.solution != null || !r.aborted) return r.copy(nodes = used)
                if (used >= totalNodes) break
            }
            budget *= 2
        }
        return SolveResult(null, used, true)
    }

    /**
     * Applique une solution (pose + rotations) sur le plateau de départ et dit si le niveau est gagné.
     * Refuse une pièce absente de la réserve, hors du plateau ou posée sur une case occupée.
     */
    @Suppress("ReturnCount")
    fun checkSolution(
        level: Level,
        place: List<SolStep>,
        rotate: List<SolStep> = emptyList(),
    ): Boolean {
        val grid = startGrid(level)
        val left = HashMap<String, Int>()
        for (p in level.tray) left[p.key] = (left[p.key] ?: 0) + 1
        for (p in place) {
            if (p.x < 0 || p.y < 0 || p.x >= level.w || p.y >= level.h) return false
            val kind = p.kind ?: return false
            val k = TrayPiece(kind, p.c).key
            val n = left[k] ?: 0
            if (n == 0) return false
            left[k] = n - 1
            val i = p.y * level.w + p.x
            if (grid[i] != null) return false
            grid[i] = Cell(kind, p.o, p.c)
        }
        for (r in rotate) {
            val i = r.y * level.w + r.x
            val g = grid[i]
            if (g == null || !g.rot) return false
            grid[i] = g.copy(o = r.o)
        }
        return Optics.isWin(grid, Optics.trace(level.w, level.h, grid))
    }
}

/** Une recherche : plateau compact, réserve restante, pièces posées. */
private class Search(
    private val level: Level,
    private val maxNodes: Int,
    private val sign: Int,
) {
    private class Kind(
        val key: String,
        val kind: Int,
        val c: Int,
        val n: Int,
    )

    private class Placed(
        val i: Int,
        val key: String,
        val o: Int,
    )

    private val base = startGrid(level).map { g -> if (g != null && g.kind == PieceKind.SRC) g.copy(o = g.d) else g }
    private val rotIdx = base.indices.filter { base[it]?.rot == true }
    private val count = LinkedHashMap<String, Int>()
    private val proto = HashMap<String, TrayPiece>()
    private val kinds: List<Kind>
    private var left = level.tray.size
    private var nodes = 0
    private var aborted = false
    private val placed = ArrayList<Placed>()
    private val board = CompactBoard(level.w, level.h, base)

    init {
        for (p in level.tray) {
            count[p.key] = (count[p.key] ?: 0) + 1
            proto[p.key] = p
        }
        kinds = count.keys.map { k -> proto.getValue(k).let { Kind(k, CompactBoard.code(it.kind), it.c ?: 0, it.kind.orientations) } }
    }

    fun run(): SolveResult {
        for (combo in combos()) {
            rotIdx.forEachIndexed { j, ix -> board.ori[ix] = combo[j] }
            if (dfs()) {
                val place =
                    placed.map { p ->
                        val tp = proto.getValue(p.key)
                        SolStep(p.i % level.w, p.i / level.w, tp.kind, p.o, tp.c)
                    }
                val rotate = rotIdx.mapIndexed { j, ix -> SolStep(ix % level.w, ix / level.w, null, combo[j]) }
                return SolveResult(Solution(place, rotate), nodes, false)
            }
            if (aborted) break
        }
        return SolveResult(null, nodes, aborted)
    }

    /** Toutes les combinaisons d'orientation des pièces fixes orientables. */
    private fun combos(): List<IntArray> {
        val out = ArrayList<IntArray>()
        val acc = IntArray(rotIdx.size)

        fun rec(i: Int) {
            if (i == rotIdx.size) {
                out.add(acc.copyOf())
                return
            }
            val g = requireNotNull(base[rotIdx[i]])
            for (o in 0 until g.kind.orientations) {
                acc[i] = o
                rec(i + 1)
            }
        }
        rec(0)
        return out
    }

    @Suppress("ReturnCount", "NestedBlockDepth")
    private fun dfs(): Boolean {
        if (nodes++ > maxNodes) {
            aborted = true
            return false
        }
        val r = board.probe(sign)
        if (r.win) return true
        val c = r.frontier
        if (left == 0 || c < 0 || r.doomed) return false
        // d'abord laisser la case vide (la plupart des cases le restent dans une solution)
        board.empty[c] = 1
        val keep = dfs()
        board.empty[c] = 0
        if (keep || aborted) return keep
        for (pk in kinds) {
            if ((count[pk.key] ?: 0) == 0) continue
            for (o in 0 until pk.n) {
                board.kind[c] = pk.kind
                board.ori[c] = o
                board.col[c] = pk.c
                count[pk.key] = (count[pk.key] ?: 0) - 1
                left--
                placed.add(Placed(c, pk.key, o))
                val ok = dfs()
                board.kind[c] = CompactBoard.EMPTY
                board.ori[c] = 0
                board.col[c] = 0
                count[pk.key] = (count[pk.key] ?: 0) + 1
                left++
                if (ok) return true
                placed.removeAt(placed.lastIndex)
                if (aborted) return false
            }
        }
        return false
    }
}
