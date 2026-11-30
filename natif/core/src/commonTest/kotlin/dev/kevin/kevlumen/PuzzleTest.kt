package dev.kevin.kevlumen

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.rules.MAX_HISTORY
import dev.kevin.kevlumen.domain.rules.Puzzle
import dev.kevin.kevlumen.domain.rules.PuzzleEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PuzzleTest {
    @Test
    fun historyIsBounded() {
        val p = Puzzle(Levels.level(1), 1)
        val i = p.idx(4, 4)
        repeat(MAX_HISTORY + 20) { assertTrue(p.rotateAt(i)) }
        assertEquals(MAX_HISTORY, p.historySize)
        var undone = 0
        while (p.undo()) undone++
        assertEquals(MAX_HISTORY, undone)
    }

    @Test
    fun eventsAndBump() {
        val events = mutableListOf<PuzzleEvent>()
        val p = Puzzle(Levels.level(12), 12) { events += it }
        val slot = p.tray.indexOfFirst { it.kind == PieceKind.FLT }
        val free = p.grid.indexOfFirst { it == null }
        assertTrue(p.place(TrayPiece(PieceKind.FLT, p.tray[slot].c), 0, free, slot))
        assertFalse(p.rotateAt(free))
        assertEquals(listOf(PuzzleEvent.Load, PuzzleEvent.Place(free), PuzzleEvent.Bump(free)), events)
        assertTrue(p.undo())
        assertEquals(PuzzleEvent.Undo(emptyList()), events.last())
        assertTrue(p.reset())
        assertEquals(0, p.historySize)
    }

    @Test
    fun prismFacesIncomingLight() {
        val p = Puzzle(Levels.level(0), 0)
        // La source du niveau 1 tire vers la droite depuis (2, 4) : la case (3, 4) reçoit la lumière par la gauche.
        assertEquals(0, p.incomingDir(p.idx(3, 4)))
        assertEquals(-1, p.incomingDir(0))
    }
}
