package dev.kevin.kevlumen

import dev.kevin.kevlumen.data.repository.ProgressRepositoryImpl
import dev.kevin.kevlumen.data.repository.SAVE_KEY
import dev.kevin.kevlumen.domain.model.PartieSave
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.rules.PuzzleEvent
import dev.kevin.kevlumen.domain.usecase.LoadLevelUseCase
import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.domain.usecase.RecordWinUseCase
import dev.kevin.kevlumen.domain.usecase.ResetProgressUseCase
import dev.kevin.kevlumen.domain.usecase.SavePartieUseCase
import dev.kevin.kevlumen.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.SaveSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCasesTest {
    private val store = MemoryStore()
    private val repo = ProgressRepositoryImpl(store)

    /** Niveau 1 (« Premier reflet ») joué par sa solution enregistrée. */
    private fun solveLevel0(
        loadLevel: LoadLevelUseCase,
        hints: Int = 0,
    ): LoadLevelUseCase.Loaded {
        val loaded = loadLevel(0)
        val p = loaded.puzzle
        repeat(hints) { p.useHint() }
        for (s in p.level.sol) {
            val proto = TrayPiece(requireNotNull(s.kind), s.c)
            p.place(proto, s.o, p.idx(s.x, s.y), p.tray.indexOfFirst { it.key == proto.key })
        }
        return loaded
    }

    @Test
    fun partieSavedThenResumed() {
        val loaded = LoadLevelUseCase(repo)(3)
        assertFalse(loaded.resumed)
        val p = loaded.puzzle
        val slot = p.tray.indices.first { p.tray[it].n > 0 }
        val free = p.grid.indexOfFirst { it == null }
        assertTrue(p.place(TrayPiece(p.tray[slot].kind, p.tray[slot].c), 0, free, slot))
        assertTrue(SavePartieUseCase(repo)(p))
        assertTrue(SavePartieUseCase(repo)(p), "rien de neuf : rien à écrire")
        assertNotNull(repo.progress.value.parties[3])

        val again = ProgressRepositoryImpl(store)
        val events = mutableListOf<PuzzleEvent>()
        val resumed = LoadLevelUseCase(again)(3) { events += it }
        assertTrue(resumed.resumed)
        assertEquals(p.grid, resumed.puzzle.grid)
        assertEquals(1, resumed.puzzle.moves)

        // Revenu à l'état neuf : la partie est oubliée.
        assertTrue(p.reset())
        assertTrue(SavePartieUseCase(repo)(p))
        assertNull(repo.progress.value.parties[3])
        assertTrue(SavePartieUseCase(repo)(p))
        assertEquals(PuzzleEvent.Load, events.first())
    }

    @Test
    fun incoherentPartieIsDropped() {
        repo.update { it.copy(parties = mapOf(0 to PartieSave(listOf(PartieSave.Placed(22, "mir", 0)), emptyList(), 1, 0))) }
        val loaded = LoadLevelUseCase(repo)(0)
        assertFalse(loaded.resumed)
        assertTrue(
            repo.progress.value.parties
                .isEmpty(),
        )
    }

    @Test
    fun winIsRecordedAndPartieForgotten() {
        val loadLevel = LoadLevelUseCase(repo)
        val loaded = solveLevel0(loadLevel)
        SavePartieUseCase(repo)(loaded.puzzle)
        assertNotNull(repo.progress.value.parties[0])
        assertTrue(loaded.puzzle.declareWin())
        assertEquals(3, RecordWinUseCase(repo)(loaded.puzzle, today = 100).stars)
        assertEquals(mapOf(0 to 3), ObserveProgressUseCase(repo)().value.done)
        assertTrue(
            repo.progress.value.parties
                .isEmpty(),
        )
        // Moins bien la seconde fois : le meilleur score reste.
        val second = solveLevel0(loadLevel, hints = 2).puzzle
        assertTrue(second.declareWin())
        assertEquals(1, RecordWinUseCase(repo)(second, today = 100).stars)
        assertEquals(3, repo.progress.value.done[0])
    }

    @Test
    fun settingsAndReset() {
        assertTrue(UpdateSettingsUseCase(repo).invoke { it.copy(music = 0.25, haptics = false, reducedFx = true) })
        repo.update { it.copy(done = mapOf(4 to 2)) }
        ResetProgressUseCase(repo)()
        assertTrue(
            repo.progress.value.done
                .isEmpty(),
        )
        assertEquals(0.25, repo.progress.value.settings.music)
        assertFalse(repo.progress.value.settings.haptics)
        val reloaded = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.MAIN, reloaded.source)
        assertEquals(repo.progress.value, reloaded.progress.value)
    }

    @Test
    fun damagedSaveFallsBackToBackup() {
        repo.update { it.copy(done = mapOf(1 to 3)) }
        repo.update { it.copy(done = mapOf(1 to 3, 2 to 2)) }
        store.write(SAVE_KEY, "{abîmée")
        val reloaded = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.BACKUP, reloaded.source)
        assertEquals(mapOf(1 to 3), reloaded.progress.value.done)
        store.write("$SAVE_KEY.bak", "")
        store.write(SAVE_KEY, "")
        assertEquals(SaveSource.FRESH, ProgressRepositoryImpl(store).source)
    }

    @Test
    fun levelIndexIsClamped() {
        assertEquals(29, LoadLevelUseCase(repo)(99).puzzle.index)
        assertEquals(0, LoadLevelUseCase(repo)(-1).puzzle.index)
    }
}
