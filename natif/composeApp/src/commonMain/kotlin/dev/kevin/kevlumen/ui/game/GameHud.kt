package dev.kevin.kevlumen.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.hint
import dev.kevin.kevlumen.resources.hint_free_state
import dev.kevin.kevlumen.resources.level_number
import dev.kevin.kevlumen.resources.levels
import dev.kevin.kevlumen.resources.restart
import dev.kevin.kevlumen.resources.undo
import dev.kevin.kevlumen.ui.components.GlassIconButton
import dev.kevin.kevlumen.ui.components.LumenIcons
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Actions de la barre du haut. */
class HudActions(
    val levels: () -> Unit,
    val undo: () -> Unit,
    val restart: () -> Unit,
    val hint: () -> Unit,
)

/**
 * Barre du haut : niveaux, annuler, titre du niveau, recommencer, indice. Quatre boutons d'au moins 44 dp
 * (le son se règle dans les réglages) ; le bouton d'indice porte le nombre d'indices offerts.
 */
@Composable
fun GameHud(
    index: Int,
    name: String,
    freeHints: Int,
    actions: HudActions,
    buttonSize: Dp,
    modifier: Modifier = Modifier,
) {
    val gap = if (buttonSize < Dimens.iconButton) Spacing.xs + Spacing.xxs else Spacing.s
    Row(
        modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        GlassIconButton(
            LumenIcons.Levels,
            stringResource(Res.string.levels),
            actions.levels,
            Modifier.testTag("hud-niveaux"),
            size = buttonSize,
        )
        GlassIconButton(LumenIcons.Undo, stringResource(Res.string.undo), actions.undo, Modifier.testTag("annuler"), size = buttonSize)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(Res.string.level_number, index + 1).uppercase(),
                style = LumenTheme.type.overline,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                name,
                style = LumenTheme.type.hudTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
        }
        GlassIconButton(
            LumenIcons.Restart,
            stringResource(Res.string.restart),
            actions.restart,
            Modifier.testTag("recommencer"),
            size = buttonSize,
        )
        Box {
            GlassIconButton(
                LumenIcons.Hint,
                stringResource(Res.string.hint),
                actions.hint,
                Modifier.testTag("indice"),
                size = buttonSize,
                state = if (freeHints > 0) pluralStringResource(Res.plurals.hint_free_state, freeHints, freeHints) else null,
            )
            if (freeHints > 0) HintBadge(freeHints, Modifier.align(Alignment.TopEnd))
        }
    }
}

/** Pastille dorée : nombre d'indices offerts (ils ne coûtent pas d'étoile). */
@Composable
private fun HintBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .offset(x = Spacing.xxs, y = -Spacing.xxs)
            .size(Dimens.hintBadge)
            .background(LumenColors.Action, CircleShape)
            .clearAndSetSemantics { }
            .testTag("indices-offerts"),
        contentAlignment = Alignment.Center,
    ) {
        Text(count.toString(), style = LumenTheme.type.badge, maxLines = 1)
    }
}
