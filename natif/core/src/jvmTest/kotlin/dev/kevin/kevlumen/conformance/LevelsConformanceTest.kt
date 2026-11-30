package dev.kevin.kevlumen.conformance

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.Level
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlin.test.Test
import kotlin.test.assertEquals

/** Les 30 niveaux et les 6 chapitres sont identiques à ceux du jeu web. */
class LevelsConformanceTest {
    private val fx = Fixtures.load("niveaux")

    private fun levelJson(l: Level): JsonObject =
        buildJsonObject {
            put("w", l.w)
            put("h", l.h)
            putJsonArray("cells") {
                l.cells.forEach { lc ->
                    add(
                        buildJsonObject {
                            put("t", lc.cell.kind.code)
                            put("x", lc.x)
                            put("y", lc.y)
                            lc.cell.o?.let { put("o", it) }
                            lc.cell.c?.let { put("c", it) }
                            lc.cell.d?.let { put("d", it) }
                            if (lc.cell.rot) put("rot", 1)
                        },
                    )
                }
            }
            putJsonArray("tray") {
                l.tray.forEach { p ->
                    add(
                        buildJsonObject {
                            put("t", p.kind.code)
                            p.c?.let { put("c", it) }
                        },
                    )
                }
            }
            putJsonArray("sol") { l.sol.forEach { add(solStepJson(it, withKind = true)) } }
            putJsonArray("solRot") { l.solRot.forEach { add(solStepJson(it, withKind = false)) } }
            put("name", l.name)
            put("hint", l.hint)
        }

    @Test
    fun `les niveaux sont ceux du jeu web`() {
        val levels = fx["levels"]!!.arr
        assertEquals(levels.size, Levels.COUNT)
        levels.forEachIndexed { i, e ->
            val expected = JsonObject(e.obj - "cov" - "span")
            assertEquals(canon(expected), canon(levelJson(Levels.ALL[i])), "niveau $i")
        }
    }

    @Test
    fun `les chapitres sont ceux du jeu web`() {
        val chapters = fx["chapters"]!!.arr
        assertEquals(chapters.size, Levels.CHAPTERS.size)
        chapters.forEachIndexed { i, e ->
            val c = Levels.CHAPTERS[i]
            assertEquals(e.arr[0].jsonPrimitive.content, c.name)
            assertEquals(e.arr[1].i, c.first)
            assertEquals(e.arr[2].i, c.end)
        }
    }

    @Test
    fun `chapitre d'un niveau et dernier niveau`() {
        assertEquals(0, Levels.chapterOf(0))
        assertEquals(5, Levels.chapterOf(29))
        assertEquals(0, Levels.chapterOf(99))
        assertEquals(true, Levels.isLast(Levels.COUNT - 1))
        assertEquals(false, Levels.isLast(0))
        assertEquals(Levels.ALL[0], Levels.level(-3))
        assertEquals(Levels.ALL.last(), Levels.level(400))
    }
}
