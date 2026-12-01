package dev.kevin.kevlumen.presentation

import dev.kevin.kevlumen.data.repository.ProgressRepositoryImpl
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.pieceKey
import dev.kevin.kevlumen.domain.repository.ProgressRepository
import dev.kevin.kevlumen.domain.usecase.LoadLevelUseCase
import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.domain.usecase.RecordWinUseCase
import dev.kevin.kevlumen.domain.usecase.SavePartieUseCase
import dev.kevin.kevlumen.domain.usecase.SpendFreeHintUseCase
import dev.kevin.kevlumen.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevlumen.presentation.feedback.GameFeedback
import dev.kevin.kevlumen.presentation.game.GameDeps
import dev.kevin.kevlumen.presentation.game.GameViewModel
import dev.kevin.kevlumen.presentation.navigation.AppNavigator
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

class RecordingSounds : SoundPlayer {
    val played = mutableListOf<String>()
    val volumes = mutableListOf<Float>()
    val loaded = mutableMapOf<String, ByteArray>()
    var looping: Pair<String, Float>? = null
    var suspended = false

    override suspend fun load(sounds: Map<String, ByteArray>) {
        loaded += sounds
    }

    override fun play(
        name: String,
        volume: Float,
    ) {
        played += name
        volumes += volume
    }

    override fun loop(
        name: String,
        volume: Float,
    ) {
        looping = name to volume
    }

    override fun stopLoop() {
        looping = null
    }

    override fun suspendAll(suspended: Boolean) {
        this.suspended = suspended
    }
}

class RecordingHaptics : Haptics {
    val calls = mutableListOf<String>()

    override fun tick() {
        calls += "tick"
    }

    override fun click() {
        calls += "click"
    }

    override fun thud(strength: Float) {
        calls += "thud"
    }

    override fun success() {
        calls += "success"
    }

    override fun failure() {
        calls += "failure"
    }
}

/** Tout ce qu'une partie de test partage : sauvegarde en mémoire, sons et vibrations enregistrés, navigation. */
class TestWorld(
    val store: MemoryStore = MemoryStore(),
    val config: AppConfig = AppConfig(fast = true),
) {
    val repo: ProgressRepository = ProgressRepositoryImpl(store)
    val sounds = RecordingSounds()
    val haptics = RecordingHaptics()
    val navigator = AppNavigator()
    val observe = ObserveProgressUseCase(repo)
    val updateSettings = UpdateSettingsUseCase(repo)
    val feedback = GameFeedback(sounds, haptics) { observe().value.settings }

    fun deps() =
        GameDeps(
            loadLevel = LoadLevelUseCase(repo),
            savePartie = SavePartieUseCase(repo),
            recordWin = RecordWinUseCase(repo),
            observeProgress = observe,
            feedback = feedback,
            config = config,
            navigator = navigator,
            spendFreeHint = SpendFreeHintUseCase(repo),
        )

    fun game(level: Int) = GameViewModel(level, deps())
}

/**
 * Résout le niveau de la partie au doigt, comme un joueur qui suit la solution : choisir la pile, toucher
 * la case, puis faire tourner la pièce jusqu'à la bonne orientation ; enfin les pièces fixes orientables.
 */
fun GameViewModel.solve() {
    val level = dev.kevin.kevlumen.domain.levels.Levels.ALL[state.value.index]
    for (s in level.sol) {
        val kind = s.kind ?: continue
        val i = s.y * level.w + s.x
        val slot = state.value.tray.indexOfFirst { it.key == pieceKey(kind, s.c) }
        if (state.value.grid[i] == null) {
            if (state.value.selected != slot) selectSlot(slot)
            tapCell(i)
        }
        turnTo(i, s.o, kind)
    }
    for (r in level.solRot) turnTo(r.y * level.w + r.x, r.o, null)
}

private fun GameViewModel.turnTo(
    i: Int,
    o: Int,
    kind: PieceKind?,
) {
    if (kind == PieceKind.FLT) return
    var guard = 0
    while (!state.value.won && (state.value.grid[i]?.o ?: 0) != o && guard++ < MAX_TURNS) tapCell(i)
}

private const val MAX_TURNS = 4

/** Exécute un test avec un fil principal de test (les ViewModels lancent leurs tâches sur Dispatchers.Main). */
@OptIn(ExperimentalCoroutinesApi::class)
fun withMain(
    dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
    block: (TestDispatcher) -> Unit,
) {
    Dispatchers.setMain(dispatcher)
    try {
        block(dispatcher)
    } finally {
        Dispatchers.resetMain()
    }
}

/** Fil principal dont le temps n'avance que sur demande (délais de l'indice et de l'écran de victoire). */
@OptIn(ExperimentalCoroutinesApi::class)
fun steppedMain(block: (TestDispatcher) -> Unit) = withMain(StandardTestDispatcher(), block)
