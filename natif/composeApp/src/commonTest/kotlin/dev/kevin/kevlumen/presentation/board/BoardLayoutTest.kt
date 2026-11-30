package dev.kevin.kevlumen.presentation.board

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardLayoutTest {
    @Test
    fun `telephone debout - reserve en bas et plateau centre sous la barre`() {
        val lay = BoardLayout.compute(390f, 844f, hudBottom = 60f, tipBottom = 120f, w = 6, h = 7, slots = 3)
        assertFalse(lay.tray.vert)
        assertEquals(844f - BoardLayout.TRAY_BOTTOM, lay.tray.y)
        assertTrue(lay.cs in BoardLayout.MIN_CELL..BoardLayout.MAX_CELL)
        assertTrue(lay.oy >= 130f, "le plateau commence sous la bulle d'aide")
        assertTrue(lay.oy + lay.cs * 7 <= lay.tray.y)
        assertTrue(lay.ox >= BoardLayout.PAD && lay.ox + lay.cs * 6 <= 390f - BoardLayout.PAD + 1)
        assertEquals(3, lay.slots.size)
        assertEquals(195f, lay.slots[1].x)
    }

    @Test
    fun `ecran large - reserve a droite`() {
        assertTrue(BoardLayout.isWide(1000f, 600f))
        val lay = BoardLayout.compute(1000f, 600f, 50f, 0f, 9, 7, 4)
        assertTrue(lay.tray.vert)
        assertEquals(1000f - BoardLayout.TRAY_SIDE, lay.tray.x)
        assertTrue(lay.slots.all { it.x == lay.tray.x + lay.tray.w / 2 })
        assertEquals("depuis la droite", BoardLayout.hintFor("depuis le bas", 1000f, 600f))
        assertEquals("depuis le bas", BoardLayout.hintFor("depuis le bas", 400f, 800f))
    }

    @Test
    fun `cases et piles sous le doigt`() {
        val lay = BoardLayout.compute(400f, 800f, 60f, 0f, 5, 5, 2)
        val i = 2 * 5 + 3
        assertEquals(i, lay.cellAt(lay.cellCenterX(i), lay.cellCenterY(i)))
        assertEquals(-1, lay.cellAt(lay.ox - 1, lay.oy + 1))
        assertEquals(-1, lay.cellAt(lay.ox + 1, lay.oy + lay.cs * 5 + 1))
        val s = lay.slots[1]
        assertEquals(1, lay.slotAt(s.x + s.s / 2 + 3, s.y)?.i)
        assertNull(lay.slotAt(s.x, s.y - 200f))
    }

    @Test
    fun `les cases ne descendent pas sous la taille minimale`() {
        val lay = BoardLayout.compute(200f, 300f, 60f, 0f, 9, 9, 6)
        assertEquals(BoardLayout.MIN_CELL, lay.cs)
    }
}
