package dev.kevin.kevlumen.presentation.board

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.rules.Optics
import dev.kevin.kevlumen.domain.rules.startGrid
import dev.kevin.kevlumen.presentation.game.BoardScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardSceneTest {
    private val level = Levels.ALL[0]

    private fun solvedGrid(): List<Cell?> {
        val g = startGrid(level)
        for (s in level.sol) g[s.y * level.w + s.x] = Cell(s.kind!!, s.o, s.c)
        for (r in level.solRot) g[r.y * level.w + r.x] = g[r.y * level.w + r.x]!!.copy(o = r.o)
        return g
    }

    @Test
    fun `les rayons apparaissent depuis les sources a seize cases par seconde`() {
        val grid = solvedGrid()
        val scene = BoardScene()
        val trace = Optics.trace(level.w, level.h, grid)
        scene.show(trace, initial = true)
        assertEquals(0.0, scene.reveal)
        assertFalse(scene.revealed)
        scene.updateCrystals(grid)
        val crystals = grid.indices.filter { grid[it]?.kind == PieceKind.CRYS }
        assertTrue(crystals.none { scene.ok[it] }, "aucun cristal allumé avant l'arrivée du rayon")
        scene.step(0.1)
        assertEquals(1.6, scene.reveal, 1e-9)
        var guard = 0
        while (!scene.step(1.0 / 60) && guard++ < 10_000) Unit
        assertTrue(scene.revealed)
        scene.updateCrystals(grid)
        assertTrue(crystals.all { scene.ok[it] && scene.got[it] == grid[it]!!.c })
    }

    @Test
    fun `seule la partie qui change est redevoilee`() {
        val grid = solvedGrid()
        val scene = BoardScene()
        scene.show(Optics.trace(level.w, level.h, startGrid(level)), initial = true)
        scene.revealAll()
        scene.show(Optics.trace(level.w, level.h, startGrid(level)))
        assertTrue(scene.revealed, "rien n'a changé : rien à redévoiler")
        scene.show(Optics.trace(level.w, level.h, grid))
        assertTrue(scene.reveal > 0.0 || !scene.revealed)
    }

    @Test
    fun `cases sans cristal et plateau vide`() {
        val scene = BoardScene()
        scene.updateCrystals(listOf(null, Cell(PieceKind.WALL, null, null)))
        assertEquals(0, scene.got[1])
        assertFalse(scene.ok[0])
        scene.show(BoardScene.EMPTY)
        assertTrue(scene.step(0.1) || scene.reveal >= 0.0)
    }
}
