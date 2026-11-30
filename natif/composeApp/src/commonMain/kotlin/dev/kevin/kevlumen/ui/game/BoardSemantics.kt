package dev.kevin.kevlumen.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.presentation.board.BoardLayout
import dev.kevin.kevlumen.presentation.game.BoardActions
import dev.kevin.kevlumen.presentation.game.GameUiState
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.action_choose
import dev.kevin.kevlumen.resources.action_place
import dev.kevin.kevlumen.resources.action_rotate
import dev.kevin.kevlumen.resources.action_take
import dev.kevin.kevlumen.resources.hint_here
import dev.kevin.kevlumen.resources.hint_remove
import dev.kevin.kevlumen.resources.slot_left
import dev.kevin.kevlumen.resources.slot_selected
import dev.kevin.kevlumen.ui.text.fill
import dev.kevin.kevlumen.ui.text.rememberBoardWords
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Le plateau pour les lecteurs d'écran et les parcours automatisés : une zone par case (« case-i ») et
 * par pile de la réserve (« reserve-i »), décrites en mots, avec leurs actions (toucher une pile pour la
 * choisir, puis une case libre pour l'y poser ; toucher une pièce pour la tourner, ou la reprendre).
 * Ces zones n'interceptent pas le doigt : les gestes restent ceux du plateau dessiné.
 */
@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun BoardSemantics(
    state: GameUiState,
    actions: BoardActions,
    lay: BoardLayout,
) {
    val words = rememberBoardWords()
    val rotate = stringResource(Res.string.action_rotate)
    val place = stringResource(Res.string.action_place)
    val take = stringResource(Res.string.action_take)
    val choose = stringResource(Res.string.action_choose)
    val hintHere = stringResource(Res.string.hint_here)
    val hintRemove = stringResource(Res.string.hint_remove)
    val chosen = stringResource(Res.string.slot_selected)
    val got = actions.scene.got
    val cs = lay.cs.dp
    state.grid.forEachIndexed { i, g ->
        var desc = words.cell(g, i, state.w, got.getOrElse(i) { 0 })
        val h = state.hint?.hint
        if (h != null && h.i == i) {
            val hk = h.kind
            desc += ". " + if (h.remove || hk == null) hintRemove else hintHere.fill(words.name(hk, h.c))
        }
        val canPlace = g == null && state.selected >= 0
        val canRotate = g != null && (!g.fixed || g.rot) && g.kind.isRotatable
        Box(
            Modifier
                .offset((lay.ox + (i % state.w) * lay.cs).dp, (lay.oy + (i / state.w) * lay.cs).dp)
                .size(cs)
                .testTag("case-$i")
                .semantics {
                    contentDescription = desc
                    if (canPlace || canRotate) {
                        role = Role.Button
                        onClick(if (canPlace) place else rotate) {
                            actions.tapCell(i)
                            true
                        }
                    }
                    if (g != null && !g.fixed && g.kind != PieceKind.WALL && !state.won) {
                        customActions =
                            listOf(
                                CustomAccessibilityAction(take) {
                                    actions.takeBack(i)
                                    true
                                },
                            )
                    }
                },
        )
    }
    state.tray.forEachIndexed { k, s ->
        val box = lay.slots.getOrNull(k) ?: return@forEachIndexed
        val desc = pluralStringResource(Res.plurals.slot_left, s.n, words.name(s.kind, s.c), s.n)
        val sz = box.s.dp
        Box(
            Modifier
                .offset((box.x - box.s / 2).dp, (box.y - box.s / 2).dp)
                .size(sz)
                .testTag("reserve-$k")
                .semantics {
                    contentDescription = desc
                    selected = state.selected == k
                    if (state.selected == k) stateDescription = chosen
                    if (s.n > 0 && !state.won) {
                        role = Role.Button
                        onClick(choose) {
                            if (state.selected != k) actions.selectSlot(k)
                            true
                        }
                    }
                },
        )
    }
}
