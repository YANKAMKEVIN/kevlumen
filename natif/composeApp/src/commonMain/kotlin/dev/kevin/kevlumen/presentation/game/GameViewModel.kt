package dev.kevin.kevlumen.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.rules.HintExplainer
import dev.kevin.kevlumen.domain.rules.Optics
import dev.kevin.kevlumen.domain.rules.Puzzle
import dev.kevin.kevlumen.domain.rules.PuzzleEvent
import dev.kevin.kevlumen.domain.usecase.LoadLevelUseCase
import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.domain.usecase.RecordWinUseCase
import dev.kevin.kevlumen.domain.usecase.SavePartieUseCase
import dev.kevin.kevlumen.domain.usecase.SpendFreeHintUseCase
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kevlumen.presentation.feedback.GameFeedback
import dev.kevin.kevlumen.presentation.navigation.AppNavigator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Ce dont une partie a besoin. */
@Suppress("LongParameterList")
class GameDeps(
    val loadLevel: LoadLevelUseCase,
    val savePartie: SavePartieUseCase,
    val recordWin: RecordWinUseCase,
    val observeProgress: ObserveProgressUseCase,
    val feedback: GameFeedback,
    val config: AppConfig,
    val navigator: AppNavigator,
    val spendFreeHint: SpendFreeHintUseCase,
)

/**
 * Une partie (portage de src/app/game.ts, input.ts et de la détection de victoire de frame.ts) :
 * relie le moteur à l'affichage, au son et à la sauvegarde. L'interface envoie des gestes déjà
 * traduits en cases et en piles ; l'affichage avance image par image avec [tick].
 */
@Suppress("TooManyFunctions")
class GameViewModel(
    level: Int,
    private val deps: GameDeps,
) : ViewModel(),
    BoardActions {
    private val feedback = deps.feedback
    private val fast = deps.config.fast

    /** Rayons affichés et état des cristaux (lu par le dessin à chaque image). */
    override val scene = BoardScene()

    /** Cases dont la pièce vient de réapparaître (annulation) ou de refuser de tourner : animations. */
    private val pops = ArrayList<Int>()
    private val bumps = ArrayList<Int>()

    private var loading = true
    private val puzzle: Puzzle
    private val litCrystals = HashSet<Int>()
    private val litDark = HashSet<Int>()
    private var crystalOrder = 0
    private var hintSerial = 0
    private var hintJob: Job? = null
    private var winJob: Job? = null

    private val _state: MutableStateFlow<GameUiState>
    val state: StateFlow<GameUiState>

    init {
        val loaded = deps.loadLevel(level, ::onEvent)
        puzzle = loaded.puzzle
        val progress = deps.observeProgress().value
        val settings = progress.settings
        _state =
            MutableStateFlow(
                GameUiState(
                    index = puzzle.index,
                    name = puzzle.level.name,
                    levelHint = puzzle.level.hint,
                    w = puzzle.level.w,
                    h = puzzle.level.h,
                    chapter = Levels.chapterOf(puzzle.index),
                    grid = puzzle.grid.toList(),
                    tray = puzzle.tray.toList(),
                    moves = puzzle.moves,
                    hints = puzzle.hintsUsed,
                    resumed = loaded.resumed,
                    sound = settings.sound,
                    reducedFx = settings.reducedFx ?: deps.config.systemReducedMotion,
                    colorMarks = settings.colorMarks,
                    freeHints = progress.rewards.freeHints,
                ),
            )
        state = _state.asStateFlow()
        loading = false
        scene.show(puzzle.trace, initial = true)
        settle()
        viewModelScope.launch {
            deps.observeProgress().collect { p -> _state.update { it.withProgress(p) } }
        }
    }

    // --- Gestes ---

    /** Prend une pièce de la réserve (début d'un glisser). */
    override fun pickFromTray(slot: Int): Boolean {
        val s = puzzle.tray.getOrNull(slot)
        if (puzzle.won || s == null || s.n <= 0) return false
        feedback.pick()
        _state.update { it.copy(drag = HeldPiece(s.kind, s.c, 0, DragFrom.TRAY, slot), selected = -1, touched = true) }
        return true
    }

    /** Soulève une pièce mobile du plateau (un glisser commence). */
    override fun liftFromBoard(i: Int): Boolean {
        val g = puzzle.pickUp(i) ?: return false
        feedback.pick()
        _state.update { it.copy(drag = HeldPiece(g.kind, g.c, g.o ?: 0, DragFrom.BOARD, -1), hover = -2, selected = -1, touched = true) }
        refresh()
        return true
    }

    /** La pièce tenue survole la case [i] (-1 : hors du plateau) : aperçu des rayons. */
    override fun hover(i: Int) {
        val st = _state.value
        val d = st.drag ?: return
        val h = if (i >= 0 && puzzle.grid.getOrNull(i) == null) i else -1
        if (h == st.hover) return
        var held = d
        if (h >= 0) {
            if (d.kind == PieceKind.PRI) {
                val dir = puzzle.incomingDir(h)
                if (dir >= 0) held = d.copy(o = dir)
            }
            val preview = puzzle.grid.toMutableList()
            preview[h] =
                dev.kevin.kevlumen.domain.model
                    .Cell(held.kind, held.o, held.c)
            scene.show(Optics.trace(puzzle.level.w, puzzle.level.h, preview))
        } else {
            scene.show(puzzle.trace)
        }
        _state.update { it.copy(drag = held, hover = h) }
        settle()
    }

    /** Lâche la pièce tenue sur la case [i] (-1 : hors du plateau, elle retourne à la réserve). */
    override fun drop(i: Int) {
        val d = _state.value.drag ?: return
        _state.update { it.copy(drag = null, hover = -1, hint = null) }
        val proto = TrayPiece(d.kind, d.c)
        if (i >= 0 && puzzle.grid.getOrNull(i) == null) {
            puzzle.place(proto, d.o, i, if (d.from == DragFrom.TRAY) d.slot else -1, histPushed = d.from == DragFrom.BOARD)
        } else if (d.from == DragFrom.BOARD) {
            puzzle.returnPiece(proto)
        }
        scene.show(puzzle.trace)
        refresh()
    }

    /** Geste interrompu par le système : rien ne tourne, une pièce soulevée retourne sur sa case. */
    override fun cancelDrag() {
        val d = _state.value.drag ?: return
        _state.update { it.copy(drag = null, hover = -1) }
        if (d.from == DragFrom.BOARD) puzzle.undo()
        scene.show(puzzle.trace)
        refresh()
    }

    /** Toucher une pile de la réserve : la choisir (ou la reposer), pour la poser d'un toucher sur une case. */
    override fun selectSlot(slot: Int) {
        val s = puzzle.tray.getOrNull(slot)
        if (puzzle.won || s == null || s.n <= 0) return
        _state.update { it.copy(selected = if (it.selected == slot) -1 else slot, touched = true) }
    }

    /**
     * Toucher une case : pose la pièce choisie sur une case libre (un prisme se tourne vers le rayon),
     * sinon fait tourner la pièce touchée.
     */
    override fun tapCell(i: Int) {
        if (puzzle.won) return
        val sel = _state.value.selected
        val s = puzzle.tray.getOrNull(sel)
        _state.update { it.copy(touched = true) }
        if (s != null && s.n > 0 && puzzle.grid.getOrNull(i) == null) {
            val o = if (s.kind == PieceKind.PRI) puzzle.incomingDir(i).coerceAtLeast(0) else 0
            val placed = puzzle.place(TrayPiece(s.kind, s.c), o, i, sel)
            if (placed) {
                _state.update { it.copy(selected = if (puzzle.tray[sel].n > 0) sel else -1, hint = null) }
                scene.show(puzzle.trace)
                refresh()
            }
        } else {
            puzzle.rotateAt(i)
        }
    }

    /** Reprend une pièce mobile posée sur la case [i] (lecteurs d'écran, au lieu d'un glisser hors du plateau). */
    override fun takeBack(i: Int) {
        if (liftFromBoard(i)) drop(-1)
    }

    fun undo() {
        puzzle.undo()
    }

    fun reset() {
        if (puzzle.reset()) feedback.back()
    }

    private fun GameUiState.withProgress(p: Progress) =
        copy(
            sound = p.settings.sound,
            reducedFx = p.settings.reducedFx ?: deps.config.systemReducedMotion,
            colorMarks = p.settings.colorMarks,
            freeHints = p.rewards.freeHints,
        )

    /**
     * Indice : montre la pièce suivante de la solution et dit quel cristal elle sert. Il coûte une étoile,
     * sauf s'il est déjà affiché (appuyer deux fois de suite ne fait que le remontrer) ou s'il reste un
     * indice offert (gagné dans un coffre ou par la série quotidienne).
     */
    fun hint() {
        if (puzzle.won) return
        val h = puzzle.computeHint() ?: return
        val shown = _state.value.hint
        hintSerial++
        if (shown != null && shown.hint == h) {
            _state.update { it.copy(hint = shown.copy(serial = hintSerial)) }
        } else {
            val free = deps.spendFreeHint()
            if (!free) puzzle.useHint()
            feedback.hint()
            val reason = HintExplainer.explain(puzzle.level.w, puzzle.level.h, puzzle.grid, puzzle.trace, h)
            _state.update { it.copy(hint = ShownHint(h, hintSerial, reason, free), hints = puzzle.hintsUsed) }
            deps.savePartie(puzzle)
        }
        val serial = hintSerial
        hintJob?.cancel()
        hintJob =
            viewModelScope.launch {
                delay(HINT_MS)
                _state.update { if (it.hint?.serial == serial) it.copy(hint = null) else it }
            }
    }

    /** Niveau suivant (écran de victoire). */
    fun next() = deps.navigator.play(minOf(Levels.COUNT - 1, puzzle.index + 1))

    /** Retour à la liste des niveaux (barre du haut, écran de victoire, retour système). */
    fun levels() = deps.navigator.levels()

    // --- Image par image ---

    /** Avance l'apparition des rayons de [dt] secondes, allume les cristaux, détecte la victoire. */
    override fun tick(dt: Double) {
        val revealed = scene.step(dt)
        evaluate(revealed)
    }

    override fun takePops(): List<Int> = pops.toList().also { pops.clear() }

    override fun takeBumps(): List<Int> = bumps.toList().also { bumps.clear() }

    private fun settle() {
        if (fast) scene.revealAll()
        evaluate(scene.revealed)
    }

    @Suppress("CyclomaticComplexMethod", "ComplexCondition")
    private fun evaluate(revealed: Boolean) {
        val grid = puzzle.grid
        scene.updateCrystals(grid)
        var need = 0
        var okCount = 0
        for (i in grid.indices) {
            val g = grid[i] ?: continue
            when (g.kind) {
                PieceKind.CRYS -> {
                    need++
                    val ok = scene.ok[i]
                    if (ok) okCount++
                    if (ok && litCrystals.add(i)) feedback.crystal(crystalOrder++)
                    if (!ok) litCrystals.remove(i)
                }
                PieceKind.DARK -> {
                    val got = scene.got[i] != 0
                    if (got && litDark.add(i)) feedback.dark()
                    if (!got) litDark.remove(i)
                }
                else -> Unit
            }
        }
        if (!puzzle.won && revealed && need > 0 && okCount == need && _state.value.drag == null && puzzle.declareWin()) onWin()
    }

    private fun onWin() {
        feedback.win()
        val outcome = deps.recordWin(puzzle, deps.config.today())
        val last = Levels.isLast(puzzle.index)
        val info =
            WinInfo(
                titleIndex = if (last) -1 else puzzle.index % WIN_TITLES,
                stars = outcome.stars,
                moves = puzzle.moves,
                hints = puzzle.hintsUsed,
                last = last,
                performance = outcome.performance,
                chest = outcome.chest,
                chestOpened = outcome.chestOpened,
                hintsGained = outcome.hintsGained,
                streak = outcome.streak,
                streakExtended = outcome.streakExtended,
            )
        _state.update { it.copy(won = true, hint = null, selected = -1) }
        winJob =
            viewModelScope.launch {
                if (!fast) delay(WIN_SCREEN_DELAY_MS)
                _state.update { it.copy(win = info) }
            }
    }

    // --- Moteur ---

    private fun onEvent(e: PuzzleEvent) {
        if (loading) return
        when (e) {
            PuzzleEvent.Load -> {
                litCrystals.clear()
                litDark.clear()
                crystalOrder = 0
                _state.update { it.copy(drag = null, hover = -1, hint = null, selected = -1, resumed = false) }
                scene.show(puzzle.trace, initial = true)
                deps.savePartie(puzzle)
            }
            is PuzzleEvent.Rotate -> {
                feedback.rotate()
                _state.update { it.copy(hint = null) }
                scene.show(puzzle.trace)
                deps.savePartie(puzzle)
            }
            is PuzzleEvent.Place -> {
                feedback.place()
                deps.savePartie(puzzle)
            }
            PuzzleEvent.Return -> {
                feedback.back()
                deps.savePartie(puzzle)
            }
            is PuzzleEvent.Bump -> bumps.add(e.i)
            is PuzzleEvent.Undo -> {
                pops.addAll(e.restored)
                feedback.back()
                _state.update { it.copy(drag = null, hover = -1, hint = null) }
                scene.show(puzzle.trace)
                deps.savePartie(puzzle)
            }
            is PuzzleEvent.Pickup -> Unit
        }
        refresh()
    }

    private fun refresh() {
        _state.update {
            it.copy(
                grid = puzzle.grid.toList(),
                tray = puzzle.tray.toList(),
                moves = puzzle.moves,
                hints = puzzle.hintsUsed,
                won = puzzle.won,
                version = it.version + 1,
            )
        }
        settle()
    }

    companion object {
        /** Délai entre la victoire et l'écran de victoire (on laisse briller les cristaux). */
        const val WIN_SCREEN_DELAY_MS = 1100L

        /** Durée d'affichage d'un indice. */
        const val HINT_MS = 8000L

        /** Nombre de titres de victoire (« Lumière rétablie », « Magnifique »…), tirés à tour de rôle. */
        const val WIN_TITLES = 8
    }
}
