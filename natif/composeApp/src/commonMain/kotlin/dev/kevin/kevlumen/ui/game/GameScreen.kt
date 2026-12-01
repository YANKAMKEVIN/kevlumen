package dev.kevin.kevlumen.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.rules.Puzzle
import dev.kevin.kevlumen.presentation.board.BoardLayout
import dev.kevin.kevlumen.presentation.game.BoardActions
import dev.kevin.kevlumen.presentation.game.GameUiState
import dev.kevin.kevlumen.presentation.game.GameViewModel
import dev.kevin.kevlumen.presentation.game.StillBoard
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.resumed
import dev.kevin.kevlumen.ui.components.ChapterBackdrop
import dev.kevin.kevlumen.ui.components.LocalReducedFx
import dev.kevin.kevlumen.ui.text.hintWords
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Écran de partie : relie le ViewModel au plateau. */
@Composable
fun GameScreen(level: Int) {
    val vm = koinViewModel<GameViewModel>(key = "partie-$level") { parametersOf(level) }
    val state by vm.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { vm.levels() }
    GameContent(
        state = state,
        board = vm,
        hud = HudActions(levels = vm::levels, undo = vm::undo, restart = vm::reset, hint = vm::hint),
        onNext = vm::next,
    )
}

/**
 * Partie : fond du chapitre, plateau et réserve, barre du haut, bulle d'aide, écran de victoire.
 * Le plateau se place sous la barre et la bulle, mesurées à l'écran (comme le jeu web).
 */
@Composable
fun GameContent(
    state: GameUiState,
    board: BoardActions,
    hud: HudActions,
    onNext: () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalReducedFx provides state.reducedFx) {
        Box(Modifier.fillMaxSize().testTag("ecran-partie")) {
            ChapterBackdrop(state.chapter)
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val vw = maxWidth.value
                val vh = maxHeight.value
                val narrow = maxWidth < Dimens.compactWidth
                var hudBottom by remember { mutableFloatStateOf(0f) }
                var tipBottom by remember { mutableFloatStateOf(0f) }
                val tip = tipText(state, vw, vh)
                val tipEdge = if (tip.isNotEmpty()) tipBottom else 0f
                val lay =
                    remember(vw, vh, hudBottom, tipEdge, state.w, state.h, state.tray.size) {
                        BoardLayout.compute(vw, vh, hudBottom, tipEdge, state.w, state.h, state.tray.size)
                    }
                BoardView(state, board, lay, Modifier.semantics { traversalIndex = 1f })
                Column(Modifier.fillMaxWidth().semantics { traversalIndex = 0f }, horizontalAlignment = Alignment.CenterHorizontally) {
                    GameHud(
                        index = state.index,
                        name = state.name,
                        freeHints = state.freeHints,
                        actions = hud,
                        buttonSize = if (narrow) Dimens.iconButtonSmall else Dimens.iconButton,
                        modifier =
                            Modifier.onGloballyPositioned {
                                hudBottom = (it.positionInParent().y + it.size.height) / density.density
                            },
                    )
                    if (tip.isNotEmpty()) {
                        TipBubble(
                            tip,
                            dimmed = state.touched && state.index > 2,
                            modifier =
                                Modifier.padding(horizontal = Spacing.m).onGloballyPositioned {
                                    tipBottom = (it.positionInParent().y + it.size.height) / density.density
                                },
                        )
                    }
                }
                HintExplanation(state, hudBottom)
            }
            AnimatedVisibility(state.win != null, enter = fadeIn(), exit = fadeOut()) {
                state.win?.let { WinOverlay(state.index, it, onNext, hud.levels) }
            }
        }
    }
}

/**
 * Explication de l'indice affiché : une bulle posée juste sous la barre du haut, par-dessus l'aide du
 * niveau qu'elle remplace le temps de l'indice. Le plateau ne bouge pas et reste jouable.
 */
@Composable
private fun HintExplanation(
    state: GameUiState,
    hudBottom: Float,
) {
    val words = hintWords()
    val shown = state.hint
    val reason = shown?.reason
    AnimatedVisibility(
        visible = reason != null && state.win == null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (shown != null && reason != null) {
                HintBubble(
                    words.explain(reason, shown.free),
                    Modifier.align(Alignment.TopCenter).padding(start = Spacing.m, end = Spacing.m, top = hudBottom.dp + Spacing.xs),
                )
            }
        }
    }
}

/** Texte de la bulle : aide du niveau (adaptée à la place de la réserve), précédée de « partie reprise ». */
@Composable
private fun tipText(
    state: GameUiState,
    vw: Float,
    vh: Float,
): String {
    val hint = BoardLayout.hintFor(state.levelHint, vw, vh)
    if (!state.resumed) return hint
    val resumed = stringResource(Res.string.resumed)
    return if (hint.isEmpty()) resumed else "$resumed $hint"
}

@Preview
@Composable
private fun GameContentPreview() {
    LumenTheme {
        val p = Puzzle(Levels.level(12), 12)
        val board = StillBoard().also { it.scene.show(p.trace, initial = true) }
        GameContent(
            state =
                GameUiState(
                    index = 12,
                    name = p.level.name,
                    levelHint = "Glisse les pièces depuis le bas.",
                    w = p.level.w,
                    h = p.level.h,
                    chapter = 2,
                    grid = p.grid.toList(),
                    tray = p.tray.toList(),
                ),
            board = board,
            hud = HudActions({}, {}, {}, {}),
            onNext = {},
        )
    }
}
