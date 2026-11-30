package dev.kevin.kevlumen.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.hint
import dev.kevin.kevlumen.resources.level_number
import dev.kevin.kevlumen.resources.levels
import dev.kevin.kevlumen.resources.restart
import dev.kevin.kevlumen.resources.sound
import dev.kevin.kevlumen.resources.state_off
import dev.kevin.kevlumen.resources.state_on
import dev.kevin.kevlumen.resources.undo
import dev.kevin.kevlumen.ui.components.GlassIconButton
import dev.kevin.kevlumen.ui.components.LumenIcons
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Actions de la barre du haut. */
class HudActions(
    val levels: () -> Unit,
    val undo: () -> Unit,
    val restart: () -> Unit,
    val hint: () -> Unit,
    val sound: () -> Unit,
)

/** Barre du haut (`.hud` du jeu web) : niveaux, annuler, titre du niveau, recommencer, indice, son. */
@Composable
fun GameHud(
    index: Int,
    name: String,
    sound: Boolean,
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
        GlassIconButton(LumenIcons.Hint, stringResource(Res.string.hint), actions.hint, Modifier.testTag("indice"), size = buttonSize)
        GlassIconButton(
            if (sound) LumenIcons.SoundOn else LumenIcons.SoundOff,
            stringResource(Res.string.sound),
            actions.sound,
            Modifier.testTag("son"),
            size = buttonSize,
            state = stringResource(if (sound) Res.string.state_on else Res.string.state_off),
        )
    }
}
