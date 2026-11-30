package dev.kevin.kevlumen.presentation

import dev.kevin.kevlumen.presentation.feedback.Sounds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppControllerTest {
    private fun TestWorld.controller() = AppController(observe, feedback, sounds, config)

    @Test
    fun `les sons se chargent et un fichier illisible est ignore`() =
        runTest {
            val world = TestWorld()
            val c = world.controller()
            c.loadSounds { path -> if (path.endsWith("${Sounds.HINT}.wav")) error("absent") else path.encodeToByteArray() }
            assertTrue(c.isLoaded)
            assertEquals(Sounds.ALL.size - 1, world.sounds.loaded.size)
            assertEquals(AppController.soundPath(Sounds.WIN), world.sounds.loaded[Sounds.WIN]!!.decodeToString())
        }

    @Test
    fun `l'ambiance suit le son et le volume de la musique`() =
        runTest(UnconfinedTestDispatcher()) {
            val world = TestWorld()
            val c = world.controller()
            val job = launch { c.followMusic() }
            assertEquals(Sounds.AMBIENCE, world.sounds.looping?.first)
            world.updateSettings { it.copy(music = 0.2) }
            assertEquals(0.2f, world.sounds.looping?.second)
            world.updateSettings { it.copy(sound = false) }
            assertNull(world.sounds.looping)
            world.updateSettings { it.copy(sound = true, music = 0.0) }
            assertNull(world.sounds.looping)
            job.cancel()
        }

    @Test
    fun `arriere-plan - effleurement et effets reduits`() =
        runTest {
            val world = TestWorld(config = AppConfig(systemReducedMotion = true))
            val c = world.controller()
            c.onBackground(true)
            assertTrue(world.sounds.suspended)
            c.onBackground(false)
            assertFalse(world.sounds.suspended)
            c.uiTap()
            assertEquals(listOf("tick"), world.haptics.calls)
            world.updateSettings { it.copy(haptics = false) }
            c.uiTap()
            assertEquals(1, world.haptics.calls.size)
            assertTrue(c.reducedFx.first())
            world.updateSettings { it.copy(reducedFx = false) }
            assertFalse(c.reducedFx.first())
        }
}
