package dev.kevin.kevlumen.conformance

import dev.kevin.kevlumen.data.save.LumenSaveFormat
import dev.kevin.kevlumen.domain.model.PartieSave
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.Settings
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Sauvegarde : une sauvegarde du jeu web est lue exactement comme le jeu web la lit (même refus, mêmes
 * parties écartées), et la projection v3 d'une sauvegarde native s'écrit octet pour octet comme le web.
 */
class SaveConformanceTest {
    private val fx = Fixtures.load("sauvegarde")
    private val save = VersionedSave(MemoryStore(), LumenSaveFormat, "test")

    /** Texte JSON brut (sans enveloppe) -> projection v3, ou null si refusé. */
    private fun parse(text: String): JsonElement =
        runCatching {
            val raw = Json.parseToJsonElement(text) as JsonObject
            LumenSaveFormat.toJson(LumenSaveFormat.sanitize(save.migrate(raw)), web = true)
        }.getOrNull() ?: JsonNull

    @Test
    fun `lecture des sauvegardes du jeu web`() {
        for (e in fx["parsed"]!!.arr) {
            val o = e.obj
            val text = o["text"]!!.jsonPrimitive.content
            assertEquals(canon(o["out"]), canon(parse(text)), text)
        }
    }

    @Test
    fun `forme d'une partie en cours`() {
        for (e in fx["partieChecks"]!!.arr) {
            val o = e.obj
            assertEquals(o["ok"]!!.b, LumenSaveFormat.isValidPartie(o["value"]), o.toString())
        }
    }

    @Test
    fun `migrations`() {
        for (e in fx["migrations"]!!.arr) {
            val o = e.obj
            val out = parse(o["raw"].toString())
            assertEquals(o["valid"]!!.b, out != JsonNull, o.toString())
            if (o["valid"]!!.b) assertEquals(canon(o["out"]), canon(out), o.toString())
        }
    }

    @Test
    fun `ecriture identique au jeu web`() {
        val w = fx["written"]!!.obj
        val p =
            Progress(
                done = mapOf(0 to 3, 7 to 1),
                settings = Settings(sound = false, reducedFx = true),
                parties =
                    mapOf(
                        4 to
                            PartieSave(
                                placed = listOf(PartieSave.Placed(10, "mir", 1), PartieSave.Placed(11, "flt2", 0)),
                                rot = listOf(PartieSave.Turned(3, 1)),
                                moves = 7,
                                hints = 2,
                            ),
                    ),
            )
        assertEquals(w["encoded"]!!.jsonPrimitive.content, LumenSaveFormat.toJson(p, web = true).toString())
        assertEquals(canon(w["data"]), canon(LumenSaveFormat.toJson(p, web = true)))
        // La sauvegarde native (v4) se relit à l'identique.
        assertEquals(p, LumenSaveFormat.sanitize(Json.parseToJsonElement(LumenSaveFormat.encode(p)) as JsonObject))
    }
}
