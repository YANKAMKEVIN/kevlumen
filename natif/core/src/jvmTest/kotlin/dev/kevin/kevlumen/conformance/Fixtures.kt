package dev.kevin.kevlumen.conformance

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.Hint
import dev.kevin.kevlumen.domain.model.PartieSave
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.SolStep
import dev.kevin.kevlumen.domain.model.Trace
import dev.kevin.kevlumen.domain.rules.Puzzle
import dev.kevin.kevlumen.domain.rules.PuzzleEvent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.io.File

/** Lecture des fixtures de conformité produites par le jeu web (natif/spec). */
object Fixtures {
    private val dir = File(System.getProperty("kev.spec") ?: "../spec")

    fun load(name: String): JsonObject = Json.parseToJsonElement(File(dir, "$name.json").readText()).jsonObject
}

val JsonElement.obj: JsonObject get() = jsonObject
val JsonElement.arr: JsonArray get() = jsonArray
val JsonElement.i: Int get() = jsonPrimitive.int
val JsonElement.d: Double get() = jsonPrimitive.double
val JsonElement.b: Boolean get() = jsonPrimitive.boolean
val JsonElement?.isNull: Boolean get() = this == null || this is JsonNull

fun JsonObject.intOrNull(k: String): Int? = this[k]?.takeUnless { it.isNull }?.i

/** Forme canonique : tous les nombres en Double (2 et 2.0 sont égaux), pour comparer Kotlin et JavaScript. */
fun canon(e: JsonElement?): JsonElement =
    when (e) {
        null, JsonNull -> JsonNull
        is JsonObject -> JsonObject(e.mapValues { canon(it.value) })
        is JsonArray -> JsonArray(e.map { canon(it) })
        is JsonPrimitive ->
            if (e.isString || e.content == "true" || e.content == "false") e else JsonPrimitive(e.doubleOrNull ?: e.content.toDouble())
    }

/** Case du jeu web `{t, o?, c?, d?, fixed?, rot?}`. */
fun JsonElement.cell(): Cell? {
    if (isNull) return null
    val o = obj
    return Cell(
        kind = requireNotNull(PieceKind.fromCode(o["t"]!!.jsonPrimitive.content)),
        o = o.intOrNull("o"),
        c = o.intOrNull("c"),
        d = o.intOrNull("d"),
        fixed = o["fixed"]?.b ?: false,
        rot = o["rot"]?.b ?: false,
    )
}

fun cellJson(g: Cell?): JsonElement =
    if (g == null) {
        JsonNull
    } else {
        buildJsonObject {
            put("t", g.kind.code)
            g.o?.let { put("o", it) }
            g.c?.let { put("c", it) }
            g.d?.let { put("d", it) }
            if (g.fixed) put("fixed", true)
            if (g.rot) put("rot", true)
        }
    }

fun sparse(grid: List<Cell?>): JsonArray =
    buildJsonArray {
        grid.forEachIndexed { i, c ->
            if (c != null) {
                addJsonArray {
                    add(i)
                    add(cellJson(c))
                }
            }
        }
    }

private fun pairs(m: Map<Int, Int>): JsonArray =
    buildJsonArray {
        m.forEach { (k, v) ->
            addJsonArray {
                add(k)
                add(v)
            }
        }
    }

fun traceJson(t: Trace): JsonObject =
    buildJsonObject {
        putJsonArray("segs") {
            t.segments.forEach { s ->
                addJsonArray {
                    add(s.x0)
                    add(s.y0)
                    add(s.x1)
                    add(s.y1)
                    add(s.color)
                    add(s.d0)
                    add(s.d1)
                }
            }
        }
        put("hits", pairs(t.hits))
        putJsonArray("lit") { t.lit.forEach { add(it) } }
        put("hd", pairs(t.arrival))
    }

fun hintJson(h: Hint?): JsonElement =
    if (h == null) {
        JsonNull
    } else {
        buildJsonObject {
            put("i", h.i)
            h.kind?.let { put("t", it.code) }
            h.o?.let { put("o", it) }
            h.c?.let { put("c", it) }
            if (h.rot) put("rot", true)
            if (h.remove) put("remove", true)
        }
    }

fun eventJson(e: PuzzleEvent): JsonObject =
    buildJsonObject {
        when (e) {
            PuzzleEvent.Load -> put("type", "load")
            PuzzleEvent.Return -> put("type", "return")
            is PuzzleEvent.Place -> {
                put("type", "place")
                put("i", e.i)
            }
            is PuzzleEvent.Pickup -> {
                put("type", "pickup")
                put("i", e.i)
            }
            is PuzzleEvent.Rotate -> {
                put("type", "rotate")
                put("i", e.i)
            }
            is PuzzleEvent.Bump -> {
                put("type", "bump")
                put("i", e.i)
            }
            is PuzzleEvent.Undo -> {
                put("type", "undo")
                putJsonArray("restored") { e.restored.forEach { add(it) } }
            }
        }
    }

fun partieJson(s: PartieSave?): JsonElement =
    if (s == null) {
        JsonNull
    } else {
        buildJsonObject {
            putJsonArray("placed") {
                s.placed.forEach {
                    addJsonArray {
                        add(it.i)
                        add(it.key)
                        add(it.o)
                    }
                }
            }
            putJsonArray("rot") {
                s.rot.forEach {
                    addJsonArray {
                        add(it.i)
                        add(it.o)
                    }
                }
            }
            put("moves", s.moves)
            put("hints", s.hints)
        }
    }

/** État d'une partie sous la forme des fixtures ; [full] : rayons complets. */
fun stateJson(
    p: Puzzle,
    full: Boolean = false,
): JsonObject =
    buildJsonObject {
        put("cells", sparse(p.grid))
        putJsonArray("tray") { p.tray.forEach { add(it.n) } }
        put("moves", p.moves)
        put("hints", p.hintsUsed)
        put("won", p.won)
        put("hist", p.historySize)
        if (full) {
            put("trace", traceJson(p.trace))
        } else {
            put("hits", pairs(p.trace.hits))
            put("segs", p.trace.segments.size)
        }
    }

/** Étape de solution du jeu web `{x, y, t?, o, c?}`. */
fun JsonElement.solStep(): SolStep {
    val o = obj
    return SolStep(o["x"]!!.i, o["y"]!!.i, PieceKind.fromCode(o["t"]?.jsonPrimitive?.content), o.intOrNull("o") ?: 0, o.intOrNull("c"))
}

fun solStepJson(
    s: SolStep,
    withKind: Boolean,
): JsonObject =
    buildJsonObject {
        put("x", s.x)
        put("y", s.y)
        if (withKind) put("t", s.kind?.code)
        put("o", s.o)
        s.c?.let { put("c", it) }
    }
