package dev.kevin.kevlumen.domain.rules

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.Hint
import dev.kevin.kevlumen.domain.model.Level
import dev.kevin.kevlumen.domain.model.PartieSave
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Trace
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.model.TraySlot
import dev.kevin.kevlumen.domain.model.pieceKey

/** Taille maximale de l'historique d'annulation. */
const val MAX_HISTORY = 200

/** Regroupe la réserve d'un niveau en piles (dans l'ordre d'apparition). */
fun buildTray(pieces: List<TrayPiece>): List<TraySlot> {
    val m = LinkedHashMap<String, TraySlot>()
    for (p in pieces) {
        val k = p.key
        val s = m[k]
        m[k] = s?.copy(n = s.n + 1) ?: TraySlot(p.kind, p.c, 1, k)
    }
    return m.values.toList()
}

/** Plateau de départ d'un niveau (les pièces fixes à leur place). */
fun startGrid(level: Level): MutableList<Cell?> {
    val grid = MutableList<Cell?>(level.size) { null }
    for (lc in level.cells) grid[lc.y * level.w + lc.x] = lc.cell
    return grid
}

/**
 * Règles d'un niveau : poser, tourner, reprendre, annuler, indices, victoire (portage exact de
 * src/engine/puzzle.ts). Kotlin pur : aucun affichage, aucun son. L'interface écoute les [PuzzleEvent].
 */
class Puzzle(
    val level: Level,
    val index: Int = 0,
    private val listener: (PuzzleEvent) -> Unit = {},
) {
    private class Snapshot(
        val g: List<Cell?>,
        val tray: IntArray,
        val moves: Int,
    )

    private var cells: MutableList<Cell?> = startGrid(level)
    private var slots: MutableList<TraySlot> = buildTray(level.tray).toMutableList()
    private val history = ArrayDeque<Snapshot>()

    val grid: List<Cell?> get() = cells
    val tray: List<TraySlot> get() = slots
    var moves: Int = 0
        private set
    var hintsUsed: Int = 0
        private set
    var won: Boolean = false
        private set

    /** Rayons du plateau courant, recalculés après chaque coup. */
    var trace: Trace = recomputeTrace()
        private set

    val historySize: Int get() = history.size

    init {
        load()
    }

    private fun load() {
        cells = startGrid(level)
        slots = buildTray(level.tray).toMutableList()
        history.clear()
        moves = 0
        hintsUsed = 0
        won = false
        recompute()
        listener(PuzzleEvent.Load)
    }

    /** Recommence le niveau (sans effet une fois gagné). */
    fun reset(): Boolean {
        if (won) return false
        load()
        return true
    }

    private fun recomputeTrace(): Trace = Optics.trace(level.w, level.h, cells)

    private fun recompute() {
        trace = recomputeTrace()
    }

    fun idx(
        x: Int,
        y: Int,
    ): Int = y * level.w + x

    private fun snapshot(): Snapshot =
        Snapshot(
            g =
                cells.map { c ->
                    when {
                        c != null && !c.fixed -> Cell(c.kind, c.o, c.c)
                        c != null && c.rot -> Cell(c.kind, c.o)
                        else -> null
                    }
                },
            tray = IntArray(slots.size) { slots[it].n },
            moves = moves,
        )

    private fun pushHist() {
        history.addLast(snapshot())
        if (history.size > MAX_HISTORY) history.removeFirst()
    }

    /** Annule le dernier coup ; faux s'il n'y a rien à annuler. */
    fun undo(): Boolean {
        if (won || history.isEmpty()) return false
        val s = history.removeLast()
        val restored = ArrayList<Int>()
        for (i in cells.indices) {
            val c = cells[i]
            val v = s.g[i]
            if (c != null && c.fixed) {
                if (c.rot && v != null) cells[i] = c.copy(o = v.o)
            } else {
                cells[i] = v?.let { Cell(it.kind, it.o, it.c) }
                if (v != null) restored.add(i)
            }
        }
        slots.indices.forEach { slots[it] = slots[it].copy(n = s.tray[it]) }
        moves = s.moves
        recompute()
        listener(PuzzleEvent.Undo(restored))
        return true
    }

    /**
     * Pose une pièce sur la case [i] : depuis la réserve si [slot] >= 0, sinon une pièce déjà prise sur le
     * plateau ([histPushed] : l'historique a alors été poussé par [pickUp]).
     */
    fun place(
        proto: TrayPiece,
        o: Int,
        i: Int,
        slot: Int = -1,
        histPushed: Boolean = false,
    ): Boolean {
        if (won || i < 0 || i >= cells.size || cells[i] != null) return false
        if (slot >= 0) {
            val s = slots.getOrNull(slot)
            if (s == null || s.n <= 0) return false
            pushHist()
            slots[slot] = s.copy(n = s.n - 1)
        } else if (!histPushed) {
            pushHist()
        }
        cells[i] = Cell(proto.kind, o, proto.c)
        moves++
        recompute()
        listener(PuzzleEvent.Place(i))
        return true
    }

    /** Prend en main une pièce mobile du plateau (début d'un glisser). */
    fun pickUp(i: Int): Cell? {
        val g = cells.getOrNull(i)
        if (won || g == null || g.fixed) return null
        pushHist()
        cells[i] = null
        recompute()
        listener(PuzzleEvent.Pickup(i))
        return g
    }

    /** Rend à la réserve une pièce prise sur le plateau. */
    fun returnPiece(proto: TrayPiece) {
        val k = proto.key
        val at = slots.indexOfFirst { it.key == k }
        if (at >= 0) slots[at] = slots[at].copy(n = slots[at].n + 1)
        moves++
        listener(PuzzleEvent.Return)
    }

    /** Fait pivoter la pièce de la case [i] si elle peut l'être (pièce mobile, ou fixe orientable). */
    fun rotateAt(i: Int): Boolean {
        val g = cells.getOrNull(i)
        if (won || g == null || (g.fixed && !g.rot)) return false
        if (!g.kind.isRotatable) {
            listener(PuzzleEvent.Bump(i))
            return false
        }
        pushHist()
        cells[i] = g.copy(o = ((g.o ?: 0) + 1) % g.kind.orientations)
        moves++
        recompute()
        listener(PuzzleEvent.Rotate(i))
        return true
    }

    fun isSolved(): Boolean = Optics.isWin(cells, trace)

    /** Déclare la victoire si le plateau est résolu ; plus aucun coup n'est accepté ensuite. */
    fun declareWin(): Boolean {
        if (won || !isSolved()) return false
        won = true
        return true
    }

    /** Direction du rayon qui entrerait dans la case [i] (pour orienter un prisme). */
    fun incomingDir(i: Int): Int = Optics.incomingDir(level.w, trace, i)

    /** Calcule l'indice suivant sans le compter. */
    @Suppress("ReturnCount", "ComplexCondition")
    fun computeHint(): Hint? {
        for (s in level.solRot) {
            val i = idx(s.x, s.y)
            val g = cells[i]
            if (g != null && g.o != s.o) return Hint(i, g.kind, s.o, g.c, rot = true)
        }
        for (s in level.sol) {
            val i = idx(s.x, s.y)
            val g = cells[i]
            if (g == null || g.kind != s.kind || (g.o != s.o && s.kind != PieceKind.FLT) || g.c != s.c) {
                return Hint(i, s.kind, s.o, s.c)
            }
        }
        val solCells = level.sol.map { idx(it.x, it.y) }.toSet()
        for (i in cells.indices) {
            val g = cells[i]
            if (g != null && !g.fixed && i !in solCells) return Hint(i, remove = true)
        }
        return null
    }

    /** Montre un indice et le compte (chaque indice coûte une étoile). */
    fun useHint(): Hint? {
        if (won) return null
        val h = computeHint()
        if (h != null) hintsUsed++
        return h
    }

    /**
     * Partie en cours à sauvegarder, ou null si le niveau est comme neuf (rien posé, rien tourné,
     * aucun coup, aucun indice). Une partie gagnée n'est pas gardée.
     */
    fun toSave(): PartieSave? {
        if (won) return null
        val start = startGrid(level)
        val placed = ArrayList<PartieSave.Placed>()
        val rot = ArrayList<PartieSave.Turned>()
        cells.forEachIndexed { i, g ->
            if (g == null) return@forEachIndexed
            if (!g.fixed) {
                placed.add(PartieSave.Placed(i, pieceKey(g.kind, g.c), g.o ?: 0))
            } else if (g.rot && (g.o ?: 0) != (start[i]?.o ?: 0)) {
                rot.add(PartieSave.Turned(i, g.o ?: 0))
            }
        }
        if (placed.isEmpty() && rot.isEmpty() && moves == 0 && hintsUsed == 0) return null
        return PartieSave(placed, rot, moves, hintsUsed)
    }

    /**
     * Reprend une partie sauvegardée. Tout est vérifié contre le niveau (case libre au départ, pièce
     * présente dans la réserve, orientation possible, pièce fixe orientable) : au moindre écart, le
     * niveau reste neuf et la réponse est faux. L'historique d'annulation repart de zéro.
     */
    @Suppress("ReturnCount", "ComplexCondition")
    fun restore(s: PartieSave): Boolean {
        if (won) return false
        val grid = startGrid(level)
        val tray = buildTray(level.tray).toMutableList()
        for (p in s.placed) {
            val at = tray.indexOfFirst { it.key == p.key }
            val slot = tray.getOrNull(at)
            if (p.i < 0 || p.i >= grid.size || grid[p.i] != null || slot == null || slot.n <= 0 || p.o >= slot.kind.orientations) {
                return false
            }
            tray[at] = slot.copy(n = slot.n - 1)
            grid[p.i] = Cell(slot.kind, p.o, slot.c)
        }
        for (r in s.rot) {
            val g = grid.getOrNull(r.i)
            if (g == null || !g.fixed || !g.rot || r.o >= g.kind.orientations) return false
            grid[r.i] = g.copy(o = r.o)
        }
        cells = grid
        slots = tray
        history.clear()
        moves = s.moves
        hintsUsed = s.hints
        recompute()
        return true
    }
}
