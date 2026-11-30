package dev.kevin.kevlumen.conformance

import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.progress.Progression
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

/** Progression : étoiles, victoires, déblocage et totaux identiques au jeu web. */
class ProgressionConformanceTest {
    private val fx = Fixtures.load("progression")

    private fun check(
        expected: JsonObject,
        p: Progress,
        what: String,
    ) {
        assertEquals(expected["next"]!!.i, Progression.nextUnfinished(p, 30), "suivant, $what")
        assertEquals(expected["max"]!!.i, Progression.maxUnlocked(p, 30), "ouvert, $what")
        val t = Progression.totals(p)
        assertEquals(expected["totals"]!!.obj["done"]!!.i, t.done, "réussis, $what")
        assertEquals(expected["totals"]!!.obj["stars"]!!.i, t.stars, "étoiles, $what")
    }

    @Test
    fun `etoiles selon les indices`() {
        for (e in fx["starsFor"]!!.arr) assertEquals(e.arr[1].i, Progression.starsFor(e.arr[0].i))
    }

    @Test
    fun `progression vide et complete`() {
        check(fx["empty"]!!.obj, Progress(), "vide")
        check(fx["complete"]!!.obj, Progress(done = (0 until 30).associateWith { 3 }), "complète")
    }

    @Test
    fun `suite de victoires`() {
        var p = Progress()
        fx["steps"]!!.arr.forEachIndexed { k, e ->
            val o = e.obj
            val (next, stars) = Progression.recordWin(p, o["level"]!!.i, o["hints"]!!.i)
            p = next
            assertEquals(o["stars"]!!.i, stars, "étape $k")
            assertEquals(o["done"]!!.obj.mapKeys { it.key.toInt() }.mapValues { it.value.i }, p.done, "étape $k")
            check(o, p, "étape $k")
        }
    }
}
