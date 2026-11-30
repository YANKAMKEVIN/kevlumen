package dev.kevin.kevlumen.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import dev.kevin.kevlumen.presentation.board.BoardLayout
import dev.kevin.kevlumen.presentation.game.BoardActions
import dev.kevin.kevlumen.presentation.game.GameUiState
import dev.kevin.kevlumen.ui.board.BoardRenderer
import dev.kevin.kevlumen.ui.board.HeldPointer
import dev.kevin.kevlumen.ui.board.rememberFrameTime
import dev.kevin.kevlumen.ui.theme.LumenTheme
import kotlin.math.hypot

/** Ce que fait un appui sur le plateau (portage de src/app/input.ts). */
private enum class Press { NONE, TRAY, BOARD, TAP, EMPTY }

/**
 * Plateau dessiné et tactile : glisser une pièce de la réserve vers une case, toucher une pièce pour la
 * tourner, la glisser hors du plateau pour la reprendre ; toucher une pile puis une case pour poser.
 * Les lecteurs d'écran passent par [BoardSemantics], posé par-dessus.
 */
@Composable
fun BoardView(
    state: GameUiState,
    actions: BoardActions,
    lay: BoardLayout,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val renderer = remember { BoardRenderer() }
    val held = remember { HeldPointer() }
    val current = rememberUpdatedState(state)
    val layout = rememberUpdatedState(lay)
    val step = remember { FloatArray(1) }
    val time =
        rememberFrameTime { dt, t ->
            step[0] = dt
            actions.tick(dt.toDouble())
            renderer.step(dt, t, current.value, actions, layout.value, density)
        }
    val measurer = rememberTextMeasurer()
    val badge = LumenTheme.type.badge
    val digits = remember(measurer, badge, density) { DigitCache(measurer, badge) }
    Box(modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(actions, density) {
                    boardGestures(actions, current::value, layout::value, held, renderer, density)
                },
        ) {
            val t = time.floatValue
            with(renderer) { drawFrame(step[0], t, current.value, actions, layout.value, held, density, digits::get) }
        }
        BoardSemantics(state, actions, lay)
    }
}

/** Compteurs de la réserve : chiffres mesurés une fois. */
private class DigitCache(
    private val measurer: androidx.compose.ui.text.TextMeasurer,
    private val style: TextStyle,
) {
    private val cache = HashMap<Int, TextLayoutResult>()

    fun get(n: Int): TextLayoutResult = cache.getOrPut(n) { measurer.measure(n.toString(), style) }
}

@Suppress("LongParameterList", "CyclomaticComplexMethod", "LongMethod")
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.boardGestures(
    actions: BoardActions,
    state: () -> GameUiState,
    lay: () -> BoardLayout,
    held: HeldPointer,
    renderer: BoardRenderer,
    k: Float,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val st = state()
        if (st.won || st.drag != null) return@awaitEachGesture
        val l = lay()
        val sx = down.position.x / k
        val sy = down.position.y / k
        val lift = if (down.type == PointerType.Touch) l.cs * TOUCH_LIFT else 0f
        held.x = down.position.x
        held.y = down.position.y
        held.lift = lift * k
        var press = Press.NONE
        var idx = -1
        var slot = -1
        val sl = l.slotAt(sx, sy)
        if (sl != null && (st.tray.getOrNull(sl.i)?.n ?: 0) > 0) {
            if (actions.pickFromTray(sl.i)) {
                press = Press.TRAY
                slot = sl.i
            }
        } else {
            idx = l.cellAt(sx, sy)
            val g = st.grid.getOrNull(idx)
            press =
                when {
                    idx < 0 -> Press.NONE
                    g == null -> if (st.selected >= 0) Press.EMPTY else Press.NONE
                    !g.fixed -> Press.BOARD
                    g.rot -> Press.TAP
                    else -> Press.NONE
                }
        }
        if (press == Press.NONE) return@awaitEachGesture
        down.consume()
        var active = press == Press.TRAY
        var px = sx
        var py = sy
        var finished = false
        try {
            while (true) {
                val ev = awaitPointerEvent()
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                px = ch.position.x / k
                py = ch.position.y / k
                held.x = ch.position.x
                held.y = ch.position.y
                if (!ch.pressed) {
                    ch.consume()
                    finished = true
                    break
                }
                ch.consume()
                if (press == Press.BOARD && !active && hypot(px - sx, py - sy) > DRAG_THRESHOLD) {
                    if (!actions.liftFromBoard(idx)) return@awaitEachGesture
                    active = true
                }
                if (active) actions.hover(lay().cellAt(px, py - lift))
            }
        } finally {
            if (!finished && active) actions.cancelDrag()
        }
        if (!finished) {
            return@awaitEachGesture
        }
        val moved = hypot(px - sx, py - sy)
        when (press) {
            Press.TAP, Press.EMPTY -> if (moved < TAP_TOLERANCE) actions.tapCell(idx)
            Press.BOARD -> if (!active) actions.tapCell(idx) else dropAt(actions, lay(), px, py - lift, renderer, state(), k)
            Press.TRAY ->
                if (moved < DRAG_THRESHOLD && lay().cellAt(px, py - lift) < 0) {
                    actions.cancelDrag()
                    actions.selectSlot(slot)
                } else {
                    dropAt(actions, lay(), px, py - lift, renderer, state(), k)
                }
            Press.NONE -> Unit
        }
    }
}

@Suppress("LongParameterList")
private fun dropAt(
    actions: BoardActions,
    lay: BoardLayout,
    x: Float,
    y: Float,
    renderer: BoardRenderer,
    st: GameUiState,
    k: Float,
) {
    val i = lay.cellAt(x, y)
    val d = st.drag
    val placing = i >= 0 && st.grid.getOrNull(i) == null && d != null
    actions.drop(i)
    if (placing && d != null) renderer.placed(i, d.c, lay, k)
}

/** Distance (dp) au-delà de laquelle un appui devient un glisser. */
private const val DRAG_THRESHOLD = 9f

/** Tolérance (dp) d'un toucher. */
private const val TAP_TOLERANCE = 14f

/** Au doigt, la pièce tenue est décalée vers le haut (en cases) pour rester visible. */
private const val TOUCH_LIFT = 0.7f
