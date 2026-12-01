package dev.kevin.kevlumen.presentation

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PartieSave
import dev.kevin.kevlumen.domain.model.Rewards
import dev.kevin.kevlumen.domain.model.Streak
import dev.kevin.kevlumen.domain.usecase.ResetProgressUseCase
import dev.kevin.kevlumen.presentation.feedback.Sounds
import dev.kevin.kevlumen.presentation.levels.LevelsViewModel
import dev.kevin.kevlumen.presentation.navigation.Route
import dev.kevin.kevlumen.presentation.settings.SettingsViewModel
import dev.kevin.kevlumen.presentation.title.TitleViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MenuViewModelsTest {
    private fun TestWorld.title() = TitleViewModel(observe, navigator, config)

    private fun TestWorld.levels() = LevelsViewModel(observe, navigator)

    private fun TestWorld.settings() = SettingsViewModel(observe, updateSettings, ResetProgressUseCase(repo), feedback, config, navigator)

    private fun TestWorld.win(vararg levels: Pair<Int, Int>) = repo.update { p -> p.copy(done = p.done + levels) }

    @Test
    fun `jouer lance le premier niveau pas encore reussi`() =
        withMain {
            val world = TestWorld(config = AppConfig(version = "1.5.0"))
            val vm = world.title()
            assertEquals(0, vm.state.value.next)
            assertFalse(vm.state.value.started)
            assertEquals("1.5.0", vm.state.value.version)
            world.win(0 to 3, 1 to 1)
            assertEquals(2, vm.state.value.next)
            assertTrue(vm.state.value.started)
            vm.play()
            assertEquals(
                listOf(Route.Title, Route.Levels, Route.Game(2)),
                world.navigator.entries.value
                    .map { it.route },
            )
        }

    @Test
    fun `une partie en cours suffit a proposer de continuer`() =
        withMain {
            val world = TestWorld()
            world.repo.update { it.copy(parties = mapOf(0 to PartieSave(emptyList(), emptyList(), 1, 0))) }
            assertTrue(
                world
                    .title()
                    .state.value.started,
            )
        }

    @Test
    fun `le titre ouvre les niveaux l'aide et les reglages`() =
        withMain {
            val world = TestWorld()
            val vm = world.title()
            vm.levels()
            assertEquals(Route.Levels, world.navigator.current)
            world.navigator.back()
            vm.help()
            assertEquals(Route.Help, world.navigator.current)
            world.navigator.back()
            vm.settings()
            assertEquals(Route.Settings, world.navigator.current)
        }

    @Test
    fun `effets reduits du systeme par defaut puis choix du joueur`() =
        withMain {
            val world = TestWorld(config = AppConfig(systemReducedMotion = true))
            val vm = world.title()
            assertTrue(vm.state.value.reducedFx)
            world.updateSettings { it.copy(reducedFx = false) }
            assertFalse(vm.state.value.reducedFx)
        }

    @Test
    fun `la liste des niveaux suit les chapitres et ouvre trois niveaux d'avance`() =
        withMain {
            val world = TestWorld()
            val vm = world.levels()
            val s0 = vm.state.value
            assertEquals(Levels.CHAPTERS.size, s0.chapters.size)
            assertEquals(Levels.COUNT, s0.chapters.sumOf { it.levels.size })
            assertEquals(Levels.COUNT, s0.total)
            val cards = s0.chapters.flatMap { it.levels }
            assertEquals((0 until Levels.COUNT).toList(), cards.map { it.index })
            assertTrue(cards[0].current)
            assertTrue(cards[0].unlocked && !cards.last().unlocked)
            world.win(0 to 3, 1 to 2)
            world.repo.update { it.copy(parties = mapOf(2 to PartieSave(emptyList(), emptyList(), 1, 0))) }
            val s = vm.state.value
            val c = s.chapters.flatMap { it.levels }
            assertEquals(2, s.done)
            assertEquals(5, s.stars)
            assertEquals(5, s.chapters[0].stars)
            assertEquals(s.chapters[0].levels.size * 3, s.chapters[0].maxStars)
            assertEquals(3, c[0].stars)
            assertTrue(c[2].current && c[2].inProgress)
            vm.open(29)
            assertEquals(Route.Title, world.navigator.current, "un niveau verrouillé ne s'ouvre pas")
            vm.open(2)
            assertEquals(Route.Game(2), world.navigator.current)
            vm.open(99)
            assertEquals(Route.Game(2), world.navigator.current)
        }

    @Test
    fun `les reglages s'enregistrent`() =
        withMain {
            val world = TestWorld()
            val vm = world.settings()
            vm.setSound(false)
            assertFalse(vm.state.value.sound)
            vm.setSound(true)
            vm.setMusic(1.5)
            assertEquals(1.0, vm.state.value.music)
            vm.setSfx(0.25)
            assertEquals(0.25, world.repo.progress.value.settings.sfx)
            vm.previewSfx()
            assertEquals(Sounds.ROTATE, world.sounds.played.last())
            assertEquals(0.25f, world.sounds.volumes.last())
            vm.setHaptics(false)
            assertFalse(vm.state.value.haptics)
            assertTrue(vm.state.value.followsSystem)
            vm.setReducedFx(true)
            assertTrue(vm.state.value.reducedFx)
            assertFalse(vm.state.value.followsSystem)
            vm.followSystemFx()
            assertTrue(vm.state.value.followsSystem)
            assertNull(world.repo.progress.value.settings.reducedFx)
            vm.back()
        }

    @Test
    fun `effacer la progression demande confirmation et garde les reglages`() =
        withMain {
            val world = TestWorld()
            world.win(0 to 3)
            val vm = world.settings()
            vm.setMusic(0.0)
            vm.askReset()
            assertTrue(vm.state.value.confirmReset)
            vm.cancelReset()
            assertFalse(vm.state.value.confirmReset)
            assertEquals(3, world.repo.progress.value.done[0])
            vm.askReset()
            vm.confirmReset()
            assertTrue(vm.state.value.resetDone)
            assertFalse(vm.state.value.confirmReset)
            assertTrue(
                world.repo.progress.value.done
                    .isEmpty(),
            )
            assertEquals(0.0, world.repo.progress.value.settings.music)
        }

    @Test
    fun `le titre montre la serie du jour et les indices offerts`() =
        withMain {
            var day = 200L
            val world = TestWorld(config = AppConfig(today = { day }))
            assertEquals(
                0,
                world
                    .title()
                    .state.value.streak,
            )
            world.repo.update { it.copy(streak = Streak(199, 3, 5), rewards = Rewards(freeHints = 2)) }
            val vm = world.title()
            assertEquals(3, vm.state.value.streak)
            assertFalse(vm.state.value.playedToday)
            assertEquals(2, vm.state.value.freeHints)
            assertFalse(vm.state.value.finished)
            world.repo.update { it.copy(streak = Streak(200, 4, 5)) }
            assertEquals(4, vm.state.value.streak)
            assertTrue(vm.state.value.playedToday)
            // Deux jours sans jouer : la série est perdue.
            day = 202L
            assertEquals(
                0,
                world
                    .title()
                    .state.value.streak,
            )
        }

    @Test
    fun `tous les niveaux reussis - le titre propose de rejouer`() =
        withMain {
            val world = TestWorld()
            world.repo.update { p -> p.copy(done = (0 until Levels.COUNT).associateWith { 3 }) }
            val vm = world.title()
            assertTrue(vm.state.value.finished)
            assertEquals(0, vm.state.value.next)
        }

    @Test
    fun `les symboles de couleur se reglent`() =
        withMain {
            val world = TestWorld()
            val vm = world.settings()
            assertTrue(vm.state.value.colorMarks)
            vm.setColorMarks(false)
            assertFalse(vm.state.value.colorMarks)
            assertFalse(world.repo.progress.value.settings.colorMarks)
        }
}
