package dev.kevin.kevlumen

import dev.kevin.kevlumen.data.save.LumenSaveFormat
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.Settings
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SaveFormatTest {
    private val store = MemoryStore()
    private val save = VersionedSave(store, LumenSaveFormat, "k")

    private fun read(json: String): Progress? = save.decode(VersionedSave.envelope(json))

    @Test
    fun webSaveGetsNativeDefaults() {
        val p = read("""{"version":3,"done":{"2":2},"settings":{"sound":false,"reducedFx":null},"parties":{}}""")
        assertEquals(Progress(done = mapOf(2 to 2), settings = Settings(sound = false)), p)
    }

    @Test
    fun nativeSettingsRoundTrip() {
        val p = Progress(settings = Settings(music = 0.35, sfx = 1.0, haptics = false, reducedFx = false))
        val text = LumenSaveFormat.encode(p)
        assertEquals(p, read(text))
        assertEquals(true, text.contains("\"sfx\":1,"))
        assertEquals(p, LumenSaveFormat.sanitize(Json.parseToJsonElement(text) as JsonObject))
    }

    @Test
    fun badNativeSettingsAreRefused() {
        val base = """"done":{},"parties":{}"""
        assertNull(read("""{"version":4,$base,"settings":{"sound":true,"reducedFx":null,"music":2,"sfx":0.5,"haptics":true}}"""))
        assertNull(read("""{"version":4,$base,"settings":{"sound":true,"reducedFx":null,"music":0.5,"sfx":"x","haptics":true}}"""))
        assertNull(read("""{"version":4,$base,"settings":{"sound":true,"reducedFx":null,"music":0.5,"sfx":0.5,"haptics":1}}"""))
        assertNull(read("""{"version":4,$base}"""))
        assertNull(read("""{"version":5,$base}"""))
        assertNull(read("""{"version":3,"done":{}}"""))
        assertNotNull(read("""{"version":4,$base,"settings":{"sound":true,"reducedFx":true,"music":0,"sfx":1,"haptics":true}}"""))
    }

    @Test
    fun writeKeepsBackup() {
        assertEquals(true, save.write(Progress(done = mapOf(0 to 1))))
        assertEquals(true, save.write(Progress(done = mapOf(0 to 2))))
        assertEquals(mapOf(0 to 1), save.decode(store.read("k.bak"))?.done)
    }
}
