package dev.kevin.kevlumen

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.Hint
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.rules.HintExplainer
import dev.kevin.kevlumen.domain.rules.HintReason
import dev.kevin.kevlumen.domain.rules.Optics
import dev.kevin.kevlumen.domain.rules.Puzzle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HintExplainerTest {
    private fun explain(p: Puzzle): HintReason? {
        val h = p.computeHint() ?: return null
        return HintExplainer.explain(p.level.w, p.level.h, p.grid, p.trace, h)
    }

    @Test
    fun firstLevelNamesItsCrystal() {
        val p = Puzzle(Levels.level(0), 0)
        val r = assertNotNull(explain(p))
        val crystal = p.grid.indexOfFirst { it?.kind == PieceKind.CRYS }
        assertEquals(HintReason(crystal, want = 4, got = 0), r)
        assertEquals(4, r.missing)
        assertEquals(0, r.excess)
    }

    /** Sur chaque niveau, en suivant les indices un à un : toujours une raison, sur un cristal pas encore satisfait. */
    @Test
    fun everyHintOfEveryLevelIsExplained() {
        for (index in 0 until Levels.COUNT) {
            val p = Puzzle(Levels.level(index), index)
            var steps = 0
            while (!p.isSolved()) {
                val h = assertNotNull(p.computeHint(), "niveau ${index + 1}")
                val r = assertNotNull(HintExplainer.explain(p.level.w, p.level.h, p.grid, p.trace, h), "niveau ${index + 1}")
                val g = assertNotNull(p.grid[r.crystal])
                assertTrue(g.kind == PieceKind.CRYS || g.kind == PieceKind.DARK)
                assertEquals(g.kind == PieceKind.DARK, r.dark)
                assertEquals(if (r.dark) 0 else g.c, r.want)
                assertEquals(p.trace.hits[r.crystal] ?: 0, r.got)
                assertTrue(r.want != r.got, "le cristal expliqué n'est pas encore satisfait")
                follow(p, h)
                assertTrue(++steps < 100, "niveau ${index + 1} : indices sans fin")
            }
        }
    }

    private fun follow(
        p: Puzzle,
        h: Hint,
    ) {
        val kind = h.kind
        when {
            h.remove -> {
                val g = assertNotNull(p.pickUp(h.i))
                p.returnPiece(TrayPiece(g.kind, g.c))
            }
            h.rot -> while (p.grid[h.i]?.o != h.o) assertTrue(p.rotateAt(h.i))
            kind != null -> {
                p.grid[h.i]?.let {
                    val g = assertNotNull(p.pickUp(h.i))
                    p.returnPiece(TrayPiece(g.kind, g.c))
                }
                val proto = TrayPiece(kind, h.c)
                assertTrue(p.place(proto, h.o ?: 0, h.i, p.tray.indexOfFirst { it.key == proto.key }))
            }
        }
    }

    @Test
    fun prefersTheCrystalTheHintHelps() {
        // Deux cristaux éteints ; l'indice (un miroir en bas à droite) n'éclaire que le second.
        val w = 3
        val h = 3
        val grid = MutableList<Cell?>(w * h) { null }
        grid[0] = Cell(PieceKind.CRYS, c = 1, fixed = true)
        grid[2] = Cell(PieceKind.CRYS, c = 2, fixed = true)
        grid[6] = Cell(PieceKind.SRC, c = 2, d = 0, fixed = true)
        val trace = Optics.trace(w, h, grid)
        val r = HintExplainer.explain(w, h, grid, trace, Hint(8, PieceKind.MIR, 0))
        assertEquals(HintReason(2, want = 2, got = 0), r)
    }

    @Test
    fun explainsExcessAndDarkCrystals() {
        val w = 3
        val h = 1
        val grid = MutableList<Cell?>(w * h) { null }
        grid[0] = Cell(PieceKind.SRC, c = 7, d = 0, fixed = true)
        grid[2] = Cell(PieceKind.CRYS, c = 5, fixed = true)
        val r = assertNotNull(HintExplainer.explain(w, h, grid, Optics.trace(w, h, grid), Hint(1, PieceKind.FLT, 0, 5)))
        assertEquals(HintReason(2, want = 5, got = 7), r)
        assertEquals(0, r.missing)
        assertEquals(2, r.excess)

        grid[2] = Cell(PieceKind.DARK, fixed = true)
        grid[1] = Cell(PieceKind.MIR, 0)
        val lit = grid.toMutableList().also { it[1] = null }
        val dark = assertNotNull(HintExplainer.explain(w, h, lit, Optics.trace(w, h, lit), Hint(1, PieceKind.MIR, 0)))
        assertEquals(HintReason(2, want = 0, got = 7, dark = true), dark)
    }

    @Test
    fun nothingToExplainOnceSolved() {
        val w = 2
        val h = 1
        val grid = listOf<Cell?>(Cell(PieceKind.SRC, c = 1, d = 0, fixed = true), Cell(PieceKind.CRYS, c = 1, fixed = true))
        assertNull(HintExplainer.explain(w, h, grid, Optics.trace(w, h, grid), Hint(5, remove = true)))
    }
}
