package dev.kevin.kevlumen.conformance

import dev.kevin.kevlumen.data.save.LumenSaveFormat
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.rules.Puzzle
import dev.kevin.kevlumen.domain.rules.PuzzleEvent
import dev.kevin.kevlumen.domain.rules.buildTray
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

/** Règles d'une partie : mêmes réponses, mêmes événements et même état après chaque action que le jeu web. */
class PuzzleConformanceTest {
    private val fx = Fixtures.load("partie")

    @Test
    fun `reserve de chaque niveau`() {
        fx["trays"]!!.arr.forEachIndexed { li, e ->
            val actual =
                JsonArray(
                    buildTray(Levels.ALL[li].tray).map { s ->
                        buildJsonObject {
                            put("t", s.kind.code)
                            s.c?.let { put("c", it) }
                            put("n", s.n)
                            put("k", s.key)
                        }
                    },
                )
            assertEquals(canon(e), canon(actual), "niveau $li")
        }
    }

    /** Joue une action du script et renvoie la réponse au format des fixtures. */
    private fun play(
        p: Puzzle,
        op: JsonObject,
    ): JsonElement {
        fun n(k: String) = op[k]!!.i
        return when (op["op"]!!.jsonPrimitive.content) {
            "place" -> {
                val slot = n("slot")
                val s = p.tray.getOrNull(slot)
                val proto = if (s != null) TrayPiece(s.kind, s.c) else TrayPiece(PieceKind.MIR)
                JsonPrimitive(if (slot >= 0) p.place(proto, n("o"), n("i"), slot) else false)
            }
            "move" -> {
                val g = requireNotNull(p.pickUp(n("i")))
                JsonPrimitive(p.place(TrayPiece(g.kind, g.c), n("o"), n("to"), -1, true))
            }
            "return" -> {
                val g = requireNotNull(p.pickUp(n("i")))
                p.returnPiece(TrayPiece(g.kind, g.c))
                JsonPrimitive(true)
            }
            "pickup" -> JsonPrimitive(p.pickUp(n("i")) != null)
            "rotate" -> JsonPrimitive(p.rotateAt(n("i")))
            "undo" -> JsonPrimitive(p.undo())
            "hint" -> hintJson(p.useHint())
            "computeHint" -> hintJson(p.computeHint())
            "reset" -> JsonPrimitive(p.reset())
            "declareWin" -> JsonPrimitive(p.declareWin())
            "save" -> partieJson(p.toSave())
            else -> error("Action inconnue : $op")
        }
    }

    @Test
    fun `scripts d'actions au hasard`() {
        val scripts = fx["scripts"]!!.arr
        for (sc in scripts) {
            val li = sc.obj["level"]!!.i
            val events = ArrayList<PuzzleEvent>()
            val p = Puzzle(Levels.ALL[li], li) { events += it }
            sc.obj["steps"]!!.arr.forEachIndexed { k, st ->
                events.clear()
                val o = st.obj
                val what = "niveau $li, graine ${sc.obj["seed"]}, étape $k : ${o["op"]}"
                val ret = play(p, o["op"]!!.obj)
                assertEquals(canon(o["ret"]), canon(ret), "réponse, $what")
                assertEquals(canon(o["events"]), canon(JsonArray(events.map(::eventJson))), "événements, $what")
                assertEquals(canon(o["state"]), canon(stateJson(p)), "état, $what")
            }
        }
        assertEquals(60, scripts.size)
    }

    @Test
    fun `chaque niveau joue par sa solution`() {
        for (e in fx["solutions"]!!.arr) {
            val o = e.obj
            val li = o["level"]!!.i
            val l = Levels.ALL[li]
            val p = Puzzle(l, li)
            val hints = mutableListOf(hintJson(p.computeHint()))
            for (s in l.solRot) {
                val i = p.idx(s.x, s.y)
                var guard = 0
                while ((p.grid[i]?.o ?: 0) != s.o && guard++ < 4) p.rotateAt(i)
                hints += hintJson(p.computeHint())
            }
            for (s in l.sol) {
                val proto = TrayPiece(requireNotNull(s.kind), s.c)
                val slot = p.tray.indexOfFirst { it.key == proto.key }
                p.place(proto, s.o, p.idx(s.x, s.y), slot)
                hints += hintJson(p.computeHint())
            }
            val what = "niveau $li"
            assertEquals(o["solved"]!!.b, p.isSolved(), what)
            assertEquals(o["declared"]!!.b, p.declareWin(), what)
            val after = o["afterWin"]!!.obj
            assertEquals(after["undo"]!!.b, p.undo(), what)
            assertEquals(after["reset"]!!.b, p.reset(), what)
            assertEquals(canon(after["hint"]), canon(hintJson(p.useHint())), what)
            assertEquals(canon(after["save"]), canon(partieJson(p.toSave())), what)
            assertEquals(canon(o["hints"]), canon(JsonArray(hints)), what)
            assertEquals(canon(o["state"]), canon(stateJson(p, full = true)), what)
        }
    }

    @Test
    fun `reprise d'une partie sauvegardee`() {
        val restore = fx["restore"]!!.obj
        for (e in restore["cases"]!!.arr) {
            val o = e.obj
            val li = o["level"]!!.i
            val q = Puzzle(Levels.ALL[li], li)
            val saved = o["saved"]
            val ok = if (saved == null || saved is JsonNull) false else q.restore(LumenSaveFormat.parsePartie(saved))
            assertEquals(o["ok"]!!.b, ok, "niveau $li")
            assertEquals(canon(o["state"]), canon(stateJson(q)), "niveau $li")
        }
        restore["refused"]!!.arr.forEachIndexed { k, e ->
            val o = e.obj
            val li = if (k < 8) 0 else 1
            val q = Puzzle(Levels.ALL[li], li)
            assertEquals(o["ok"]!!.b, q.restore(LumenSaveFormat.parsePartie(o["saved"])), "refus $k")
            assertEquals(canon(o["state"]), canon(stateJson(q)), "refus $k")
        }
    }
}
