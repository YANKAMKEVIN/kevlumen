package dev.kevin.kevlumen.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevlumen.presentation.game.WinInfo
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.levels
import dev.kevin.kevlumen.resources.next_level
import dev.kevin.kevlumen.resources.win_0
import dev.kevin.kevlumen.resources.win_1
import dev.kevin.kevlumen.resources.win_2
import dev.kevin.kevlumen.resources.win_3
import dev.kevin.kevlumen.resources.win_4
import dev.kevin.kevlumen.resources.win_end
import dev.kevin.kevlumen.resources.win_hints
import dev.kevin.kevlumen.resources.win_last
import dev.kevin.kevlumen.resources.win_moves
import dev.kevin.kevlumen.resources.win_stars
import dev.kevin.kevlumen.ui.components.LocalReducedFx
import dev.kevin.kevlumen.ui.components.LumenIcons
import dev.kevin.kevlumen.ui.components.PillButton
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val TITLES = listOf(Res.string.win_0, Res.string.win_1, Res.string.win_2, Res.string.win_3, Res.string.win_4)

/** Écran de victoire (`#win`) : titre, étoiles qui s'allument une à une, coups et indices, suite. */
@Composable
fun WinOverlay(
    level: Int,
    win: WinInfo,
    onNext: () -> Unit,
    onLevels: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(if (win.last) Res.string.win_last else TITLES[win.titleIndex.coerceIn(0, TITLES.lastIndex)])
    var info = pluralStringResource(Res.plurals.win_moves, win.moves, level + 1, win.moves)
    if (win.hints > 0) info += pluralStringResource(Res.plurals.win_hints, win.hints, win.hints)
    if (win.last) info += " " + stringResource(Res.string.win_end)
    val starsText = pluralStringResource(Res.plurals.win_stars, win.stars, win.stars)
    Column(
        modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0x8C0A0818), Color(0xD907060F))))
            .pointerInput(Unit) { detectTapGestures { } }
            .verticalScroll(rememberScrollState())
            .padding(Spacing.xl)
            .semantics { paneTitle = title }
            .testTag("victoire"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.weight(1f, fill = false))
        Text(
            title,
            style =
                LumenTheme.type.title.copy(
                    fontSize = LumenTheme.type.display.fontSize * TITLE_SCALE,
                ),
            textAlign = TextAlign.Center,
            modifier =
                Modifier.semantics {
                    heading()
                },
        )
        WinStars(win.stars, Modifier.padding(vertical = Spacing.m).clearAndSetSemantics { contentDescription = starsText })
        Text(info, style = LumenTheme.type.bodyDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.xl))
        if (!win.last) PillButton(stringResource(Res.string.next_level), onNext, Modifier.testTag("suivant"), main = true)
        Spacer(Modifier.height(Spacing.s))
        PillButton(stringResource(Res.string.levels), onLevels, Modifier.testTag("vers-niveaux"))
    }
}

/** Trois grandes étoiles dorées ; celles gagnées s'allument une à une avec un rebond. */
@Composable
private fun WinStars(
    lit: Int,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedFx.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(STARS) { k ->
            val on = k < lit
            val scale = remember { Animatable(if (on && !reduced) 0.3f else 1f) }
            LaunchedEffect(on) {
                if (on && !reduced) {
                    kotlinx.coroutines.delay(k * STAR_DELAY_MS)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                }
            }
            Icon(
                LumenIcons.Star,
                contentDescription = null,
                tint = if (on) LumenColors.Gold else LumenColors.Gold.copy(alpha = OFF_ALPHA),
                modifier =
                    Modifier.size(Dimens.starWin).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        rotationZ = (1f - scale.value) * -STAR_SPIN
                    },
            )
        }
    }
}

private const val STARS = 3
private const val STAR_DELAY_MS = 140L
private const val STAR_SPIN = 40f
private const val OFF_ALPHA = .18f
private const val TITLE_SCALE = .7f
