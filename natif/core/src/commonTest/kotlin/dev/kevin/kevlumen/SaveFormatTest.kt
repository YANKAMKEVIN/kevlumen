package dev.kevin.kevlumen

import dev.kevin.kevlumen.data.save.LumenSaveFormat
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.Rewards
import dev.kevin.kevlumen.domain.model.Settings
import dev.kevin.kevlumen.domain.model.Streak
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
        assertNull(read("""{"version":6,$base}"""))
        assertNull(read("""{"version":3,"done":{}}"""))
        assertNotNull(read("""{"version":4,$base,"settings":{"sound":true,"reducedFx":true,"music":0,"sfx":1,"haptics":true}}"""))
    }

    @Test
    fun v4SaveGetsRewardsAndColorMarks() {
        val settings = """"settings":{"sound":true,"reducedFx":null,"music":0.5,"sfx":0.8,"haptics":false}"""
        val p = read("""{"version":4,"done":{"0":3,"1":2},$settings,"parties":{}}""")
        assertEquals(Progress(done = mapOf(0 to 3, 1 to 2), settings = Settings(haptics = false)), p)
        assertEquals(true, p?.settings?.colorMarks)
    }

    @Test
    fun rewardsAndStreakRoundTrip() {
        val p =
            Progress(
                done = mapOf(0 to 3),
                settings = Settings(colorMarks = false),
                rewards = Rewards(freeHints = 4, chests = 2),
                streak = Streak(lastDay = 20_788, count = 3, best = 7),
            )
        val text = LumenSaveFormat.encode(p)
        assertEquals(p, read(text))
        assertEquals(true, text.contains(""""rewards":{"freeHints":4,"chests":2},"streak":{"day":20788,"count":3,"best":7}"""))
    }

    @Test
    fun unreadableRewardsOrStreakStartOver() {
        val settings = """"settings":{"sound":true,"reducedFx":null,"music":0.5,"sfx":0.8,"haptics":true,"colorMarks":true}"""
        val base = """"version":5,"done":{"3":2},$settings,"parties":{}"""
        val kept = Progress(done = mapOf(3 to 2))
        assertEquals(kept, read("""{$base}"""))
        assertEquals(kept, read("""{$base,"rewards":{"freeHints":99,"chests":0},"streak":{"day":null,"count":2,"best":2}}"""))
        assertEquals(kept, read("""{$base,"rewards":"x","streak":{"day":10,"count":3,"best":1}}"""))
        assertEquals(
            kept.copy(rewards = Rewards(2, 1), streak = Streak(10, 1, 4)),
            read("""{$base,"rewards":{"freeHints":2,"chests":1},"streak":{"day":10,"count":1,"best":4}}"""),
        )
        // Le réglage des symboles, lui, est vérifié strictement comme les autres réglages.
        val unmarked = """"settings":{"sound":true,"reducedFx":null,"music":0.5,"sfx":0.8,"haptics":true}"""
        assertNull(read("""{"version":5,"done":{},$unmarked,"parties":{}}"""))
    }

    @Test
    fun writeKeepsBackup() {
        assertEquals(true, save.write(Progress(done = mapOf(0 to 1))))
        assertEquals(true, save.write(Progress(done = mapOf(0 to 2))))
        assertEquals(mapOf(0 to 1), save.decode(store.read("k.bak"))?.done)
    }
}
