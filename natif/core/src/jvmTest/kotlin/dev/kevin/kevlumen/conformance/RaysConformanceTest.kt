package dev.kevin.kevlumen.conformance

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.rules.Optics
import kotlin.test.Test
import kotlin.test.assertEquals

/** Propagation de la lumière : mêmes segments, mêmes couleurs reçues, même ordre que le jeu web. */
class RaysConformanceTest {
    private val fx = Fixtures.load("rayons")

    @Test
    fun `nombre de couleurs primaires`() {
        fx["bits"]!!.arr.forEachIndexed { c, n -> assertEquals(n.i, Optics.bits(c)) }
    }

    @Test
    fun `rayons de chaque plateau identiques au jeu web`() {
        val cases = fx["cases"]!!.arr
        cases.forEachIndexed { k, e ->
            val o = e.obj
            val li = o["level"]!!.i
            val w = if (li >= 0) Levels.ALL[li].w else o["w"]!!.i
            val h = if (li >= 0) Levels.ALL[li].h else o["h"]!!.i
            val grid = o["grid"]!!.arr.map { it.cell() }
            val tr = Optics.trace(w, h, grid)
            assertEquals(canon(o["trace"]), canon(traceJson(tr)), "cas $k (niveau $li)")
            assertEquals(o["win"]!!.b, Optics.isWin(grid, tr), "victoire, cas $k")
            val incoming = grid.indices.map { Optics.incomingDir(w, tr, it) }
            assertEquals(o["incoming"]!!.arr.map { it.i }, incoming, "entrées, cas $k")
        }
        assertEquals(241, cases.size)
    }
}
