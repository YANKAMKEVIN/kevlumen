package dev.kevin.kevlumen.presentation.game

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Rewards
import dev.kevin.kevlumen.domain.model.pieceKey
import dev.kevin.kevlumen.domain.progress.ChestProgress
import dev.kevin.kevlumen.domain.progress.Performance
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kevlumen.presentation.TestWorld
import dev.kevin.kevlumen.presentation.feedback.Sounds
import dev.kevin.kevlumen.presentation.navigation.Route
import dev.kevin.kevlumen.presentation.solve
import dev.kevin.kevlumen.presentation.steppedMain
import dev.kevin.kevlumen.presentation.withMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameViewModelTest {
    /** Premier niveau dont la réserve contient une pièce de cette sorte. */
    private fun levelWith(kind: PieceKind): Int = Levels.ALL.indexOfFirst { l -> l.tray.any { it.kind == kind } }

    @Test
    fun `les 30 niveaux se resolvent au doigt et donnent trois etoiles`() =
        withMain {
            val world = TestWorld()
            for (level in 0 until Levels.COUNT) {
                val vm = world.game(level)
                vm.solve()
                val s = vm.state.value
                assertTrue(s.won, "niveau ${level + 1} non résolu")
                val win = assertNotNull(s.win, "écran de victoire du niveau ${level + 1}")
                assertEquals(3, win.stars)
                assertEquals(Levels.isLast(level), win.last)
                assertEquals(if (win.last) -1 else level % GameViewModel.WIN_TITLES, win.titleIndex)
                assertEquals(3, world.repo.progress.value.done[level])
                assertNull(world.repo.progress.value.parties[level], "partie gagnée gardée au niveau ${level + 1}")
            }
            assertTrue(Sounds.WIN in world.sounds.played)
            assertTrue(world.sounds.played.any { it.startsWith("cristal_") })
            assertTrue("success" in world.haptics.calls || world.haptics.calls.isNotEmpty())
        }

    @Test
    fun `une fois gagne plus aucun coup n'est accepte`() =
        withMain {
            val vm = TestWorld().game(0)
            vm.solve()
            val before = vm.state.value
            vm.tapCell(0)
            vm.undo()
            vm.reset()
            vm.hint()
            assertFalse(vm.pickFromTray(0))
            assertEquals(before.grid, vm.state.value.grid)
            assertEquals(before.moves, vm.state.value.moves)
        }

    @Test
    fun `glisser depuis la reserve pose la piece et glisser hors du plateau la rend`() =
        withMain {
            val world = TestWorld()
            val vm = world.game(levelWith(PieceKind.MIR))
            val slot =
                vm.state.value.tray
                    .indexOfFirst { it.kind == PieceKind.MIR }
            val n =
                vm.state.value.tray[slot]
                    .n
            val free =
                vm.state.value.grid
                    .indexOfFirst { it == null }
            assertTrue(vm.pickFromTray(slot))
            assertEquals(
                DragFrom.TRAY,
                vm.state.value.drag
                    ?.from,
            )
            vm.hover(free)
            assertEquals(free, vm.state.value.hover)
            vm.drop(free)
            assertNull(vm.state.value.drag)
            assertEquals(
                PieceKind.MIR,
                vm.state.value.grid[free]
                    ?.kind,
            )
            assertEquals(
                n - 1,
                vm.state.value.tray[slot]
                    .n,
            )
            assertEquals(1, vm.state.value.moves)
            assertTrue(Sounds.PICK in world.sounds.played && Sounds.PLACE in world.sounds.played)

            assertTrue(vm.liftFromBoard(free))
            assertNull(vm.state.value.grid[free])
            vm.hover(-1)
            vm.drop(-1)
            assertNull(vm.state.value.grid[free])
            assertEquals(
                n,
                vm.state.value.tray[slot]
                    .n,
            )
            assertEquals(2, vm.state.value.moves)
            assertTrue(Sounds.BACK in world.sounds.played)
        }

    @Test
    fun `lacher une piece de la reserve hors du plateau ne coute rien`() =
        withMain {
            val vm = TestWorld().game(levelWith(PieceKind.MIR))
            val slot =
                vm.state.value.tray
                    .indexOfFirst { it.kind == PieceKind.MIR }
            val n =
                vm.state.value.tray[slot]
                    .n
            vm.pickFromTray(slot)
            vm.drop(-1)
            assertEquals(
                n,
                vm.state.value.tray[slot]
                    .n,
            )
            assertEquals(0, vm.state.value.moves)
        }

    @Test
    fun `un glisser interrompu remet la piece soulevee sur sa case`() =
        withMain {
            val vm = TestWorld().game(levelWith(PieceKind.MIR))
            val slot =
                vm.state.value.tray
                    .indexOfFirst { it.kind == PieceKind.MIR }
            vm.selectSlot(slot)
            assertEquals(slot, vm.state.value.selected)
            val free =
                vm.state.value.grid
                    .indexOfFirst { it == null }
            vm.tapCell(free)
            assertEquals(
                PieceKind.MIR,
                vm.state.value.grid[free]
                    ?.kind,
            )
            vm.liftFromBoard(free)
            vm.cancelDrag()
            assertEquals(
                PieceKind.MIR,
                vm.state.value.grid[free]
                    ?.kind,
            )
            assertNull(vm.state.value.drag)
        }

    @Test
    fun `choisir deux fois la meme pile la repose`() =
        withMain {
            val vm = TestWorld().game(levelWith(PieceKind.MIR))
            vm.selectSlot(0)
            vm.selectSlot(0)
            assertEquals(-1, vm.state.value.selected)
            vm.selectSlot(99)
            assertEquals(-1, vm.state.value.selected)
        }

    @Test
    fun `un prisme survole se tourne vers le rayon`() =
        withMain {
            val level = levelWith(PieceKind.PRI)
            val vm = TestWorld().game(level)
            val l = Levels.ALL[level]
            val step = l.sol.first { it.kind == PieceKind.PRI }
            val i = step.y * l.w + step.x
            vm.solveUpTo(i)
            val slot =
                vm.state.value.tray
                    .indexOfFirst { it.kind == PieceKind.PRI }
            vm.pickFromTray(slot)
            vm.hover(i)
            assertEquals(
                step.o,
                vm.state.value.drag
                    ?.o,
            )
        }

    @Test
    fun `une piece qui ne tourne pas rebondit`() =
        withMain {
            val vm = TestWorld().game(levelWith(PieceKind.FLT))
            val slot =
                vm.state.value.tray
                    .indexOfFirst { it.kind == PieceKind.FLT }
            val free =
                vm.state.value.grid
                    .indexOfFirst { it == null }
            vm.selectSlot(slot)
            vm.tapCell(free)
            vm.takeBumps()
            vm.tapCell(free)
            assertEquals(listOf(free), vm.takeBumps())
            assertEquals(emptyList(), vm.takeBumps())
        }

    @Test
    fun `annuler fait reapparaitre la piece et reprendre la rend a la reserve`() =
        withMain {
            val world = TestWorld()
            val vm = world.game(levelWith(PieceKind.MIR))
            val slot =
                vm.state.value.tray
                    .indexOfFirst { it.kind == PieceKind.MIR }
            val free =
                vm.state.value.grid
                    .indexOfFirst { it == null }
            vm.selectSlot(slot)
            vm.tapCell(free)
            vm.tapCell(free)
            assertEquals(
                1,
                vm.state.value.grid[free]
                    ?.o,
            )
            vm.undo()
            assertEquals(
                0,
                vm.state.value.grid[free]
                    ?.o,
            )
            assertEquals(listOf(free), vm.takePops())
            vm.takeBack(free)
            assertNull(vm.state.value.grid[free])
            vm.reset()
            assertEquals(0, vm.state.value.moves)
            assertNull(world.repo.progress.value.parties[vm.state.value.index])
        }

    @Test
    fun `l'indice coute une etoile une seule fois et s'efface apres six secondes`() =
        steppedMain { main ->
            val world = TestWorld()
            val vm = world.game(0)
            main.scheduler.runCurrent()
            vm.hint()
            val shown = assertNotNull(vm.state.value.hint)
            assertEquals(1, vm.state.value.hints)
            vm.hint()
            assertEquals(1, vm.state.value.hints)
            assertTrue(
                vm.state.value.hint!!
                    .serial > shown.serial,
            )
            assertEquals(
                1,
                world.repo.progress.value.parties[0]
                    ?.hints,
            )
            main.scheduler.advanceTimeBy(GameViewModel.HINT_MS - 1)
            main.scheduler.runCurrent()
            assertNotNull(vm.state.value.hint)
            main.scheduler.advanceTimeBy(2)
            main.scheduler.runCurrent()
            assertNull(vm.state.value.hint)
            vm.solve()
            main.scheduler.runCurrent()
            assertEquals(
                2,
                vm.state.value.win
                    ?.stars,
            )
        }

    @Test
    fun `l'ecran de victoire attend que les rayons aient brille`() =
        steppedMain { main ->
            val world = TestWorld(config = AppConfig(fast = false))
            val vm = world.game(0)
            vm.solve()
            assertFalse(vm.state.value.won, "victoire avant que les rayons n'arrivent")
            repeat(FRAMES) { vm.tick(1.0 / FPS) }
            assertTrue(vm.state.value.won)
            assertNull(vm.state.value.win)
            main.scheduler.advanceTimeBy(GameViewModel.WIN_SCREEN_DELAY_MS + 1)
            main.scheduler.runCurrent()
            assertNotNull(vm.state.value.win)
        }

    @Test
    fun `une partie quittee se retrouve telle quelle`() =
        withMain {
            val world = TestWorld()
            val level = levelWith(PieceKind.MIR)
            val first = world.game(level)
            val slot =
                first.state.value.tray
                    .indexOfFirst { it.kind == PieceKind.MIR }
            val free =
                first.state.value.grid
                    .indexOfFirst { it == null }
            first.selectSlot(slot)
            first.tapCell(free)
            first.tapCell(free)
            val again = world.game(level)
            assertTrue(again.state.value.resumed)
            assertEquals(first.state.value.grid, again.state.value.grid)
            assertEquals(2, again.state.value.moves)
            again.reset()
            assertFalse(again.state.value.resumed)
        }

    @Test
    fun `la partie suit les reglages et le son coupe compris`() =
        withMain {
            val world = TestWorld()
            val vm = world.game(0)
            world.updateSettings { it.copy(sound = false, colorMarks = false) }
            assertFalse(vm.state.value.sound)
            assertFalse(vm.state.value.colorMarks)
            assertFalse(world.repo.progress.value.settings.sound)
            world.sounds.played.clear()
            vm.hint()
            assertTrue(world.sounds.played.isEmpty())
            world.updateSettings { it.copy(reducedFx = true) }
            assertTrue(vm.state.value.reducedFx)
        }

    @Test
    fun `niveau suivant et retour a la liste`() =
        withMain {
            val world = TestWorld()
            world.navigator.open(Route.Levels)
            world.navigator.play(4)
            val vm = world.game(4)
            vm.next()
            assertEquals(Route.Game(5), world.navigator.current)
            vm.levels()
            assertEquals(Route.Levels, world.navigator.current)
            val last = world.game(Levels.COUNT - 1)
            world.navigator.play(Levels.COUNT - 1)
            last.next()
            assertEquals(Route.Game(Levels.COUNT - 1), world.navigator.current)
        }

    /** Pose la solution jusqu'à la case [stop] exclue. */
    private fun GameViewModel.solveUpTo(stop: Int) {
        val l = Levels.ALL[state.value.index]
        for (s in l.sol) {
            val i = s.y * l.w + s.x
            if (i == stop) return
            val slot = state.value.tray.indexOfFirst { it.key == pieceKey(s.kind!!, s.c) }
            selectSlot(slot)
            tapCell(i)
            if (s.kind != PieceKind.FLT) repeat(4) { if (state.value.grid[i]?.o != s.o) tapCell(i) }
            if (state.value.selected >= 0) selectSlot(state.value.selected)
        }
    }

    @Test
    fun `un indice offert ne coute pas d'etoile et l'indice dit quel cristal il sert`() =
        withMain {
            val world = TestWorld()
            world.repo.update { it.copy(rewards = Rewards(freeHints = 1)) }
            val vm = world.game(0)
            assertEquals(1, vm.state.value.freeHints)
            vm.hint()
            val shown = assertNotNull(vm.state.value.hint)
            assertTrue(shown.free)
            assertEquals(0, vm.state.value.hints)
            assertEquals(0, vm.state.value.freeHints)
            assertEquals(0, world.repo.progress.value.rewards.freeHints)
            val reason = assertNotNull(shown.reason)
            assertEquals(
                PieceKind.CRYS,
                vm.state.value.grid[reason.crystal]
                    ?.kind,
            )
            assertEquals(4, reason.want)
            assertEquals(0, reason.got)
            // Le même indice remontré garde son explication et ne coûte toujours rien.
            vm.hint()
            assertEquals(
                reason,
                vm.state.value.hint
                    ?.reason,
            )
            assertEquals(0, vm.state.value.hints)
            vm.solve()
            assertEquals(
                3,
                vm.state.value.win
                    ?.stars,
            )
            // Plus d'indice offert : le suivant coûte une étoile.
            val next = world.game(1)
            next.hint()
            assertFalse(assertNotNull(next.state.value.hint).free)
            assertEquals(1, next.state.value.hints)
        }

    @Test
    fun `la victoire nomme la performance puis remplit le coffre et prolonge la serie`() =
        withMain {
            var day = 100L
            val world = TestWorld(config = AppConfig(fast = true, today = { day }))
            val first = world.game(0)
            first.solve()
            val w0 = assertNotNull(first.state.value.win)
            assertEquals(Performance.PERFECT, w0.performance)
            assertEquals(ChestProgress(1, 10), w0.chest)
            assertFalse(w0.chestOpened)
            assertEquals(1, w0.streak)
            assertFalse(w0.streakExtended)
            assertEquals(0, w0.hintsGained)

            day = 101L
            val second = world.game(1)
            second.solve()
            val w1 = assertNotNull(second.state.value.win)
            assertTrue(w1.streakExtended)
            assertEquals(2, w1.streak)
            assertEquals(1, w1.hintsGained)
            assertFalse(w1.chestOpened)
            assertEquals(1, world.repo.progress.value.rewards.freeHints)

            for (level in 2 until 9) world.game(level).solve()
            val tenth = world.game(9)
            assertEquals(1, tenth.state.value.freeHints)
            tenth.solve()
            val w9 = assertNotNull(tenth.state.value.win)
            assertTrue(w9.chestOpened)
            assertEquals(3, w9.hintsGained)
            assertEquals(ChestProgress(0, 10), w9.chest)
            assertEquals(4, tenth.state.value.freeHints)
            assertEquals(Rewards(freeHints = 4, chests = 1), world.repo.progress.value.rewards)
        }

    @Test
    fun `avec un indice la phrase de victoire le dit`() =
        withMain {
            val vm = TestWorld().game(0)
            vm.hint()
            vm.solve()
            val win = assertNotNull(vm.state.value.win)
            assertEquals(2, win.stars)
            assertEquals(Performance.ONE_HINT, win.performance)
        }

    private companion object {
        const val FPS = 60.0
        const val FRAMES = 600
    }
}
