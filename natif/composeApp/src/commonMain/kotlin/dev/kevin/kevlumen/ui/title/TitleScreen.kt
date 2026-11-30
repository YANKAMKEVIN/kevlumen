package dev.kevin.kevlumen.ui.title

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevlumen.presentation.title.TitleUiState
import dev.kevin.kevlumen.presentation.title.TitleViewModel
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.app_name
import dev.kevin.kevlumen.resources.how_to_play
import dev.kevin.kevlumen.resources.levels
import dev.kevin.kevlumen.resources.play
import dev.kevin.kevlumen.resources.resume
import dev.kevin.kevlumen.resources.settings
import dev.kevin.kevlumen.resources.tagline
import dev.kevin.kevlumen.resources.title_footer
import dev.kevin.kevlumen.resources.version
import dev.kevin.kevlumen.ui.board.TitleBeams
import dev.kevin.kevlumen.ui.board.rememberFrameTime
import dev.kevin.kevlumen.ui.components.LocalReducedFx
import dev.kevin.kevlumen.ui.components.MotesLayer
import dev.kevin.kevlumen.ui.components.PillButton
import dev.kevin.kevlumen.ui.components.TitleBackdrop
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

/** Actions du menu titre. */
class TitleActions(
    val play: () -> Unit,
    val levels: () -> Unit,
    val help: () -> Unit,
    val settings: () -> Unit,
)

@Composable
fun TitleScreen(vm: TitleViewModel = koinViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    TitleContent(state, TitleActions(vm::play, vm::levels, vm::help, vm::settings))
}

/**
 * Écran titre (`#title`) : affiche peinte, rayons décoratifs, « KevLumen » aux couleurs du spectre,
 * et le menu. Tout tient à l'écran, même téléphone couché (le menu se resserre, puis défile).
 */
@Composable
fun TitleContent(
    state: TitleUiState,
    actions: TitleActions,
) {
    CompositionLocalProvider(LocalReducedFx provides state.reducedFx) {
        Box(Modifier.fillMaxSize().testTag("ecran-titre")) {
            TitleBackdrop()
            DecorativeBeams()
            MotesLayer()
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val short = maxHeight < SHORT_HEIGHT
                val gap = if (short) Spacing.xs else Spacing.s
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                ) {
                    GameTitle(if (short) 64.sp else 84.sp)
                    Text(
                        stringResource(Res.string.tagline).uppercase(),
                        style = LumenTheme.type.tagline,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier.padding(
                                top = if (short) Spacing.xs else Spacing.m,
                                bottom = if (short) Spacing.s else Spacing.xl,
                            ),
                    )
                    PillButton(
                        stringResource(if (state.started) Res.string.resume else Res.string.play),
                        actions.play,
                        Modifier.testTag("jouer"),
                        main = true,
                        compact = short,
                    )
                    PillButton(stringResource(Res.string.levels), actions.levels, Modifier.testTag("niveaux"), compact = short)
                    PillButton(stringResource(Res.string.how_to_play), actions.help, Modifier.testTag("aide"), compact = short)
                    PillButton(stringResource(Res.string.settings), actions.settings, Modifier.testTag("reglages"), compact = short)
                    Spacer(Modifier.height(if (short) Spacing.xs else Spacing.l))
                    Text(stringResource(Res.string.title_footer), style = LumenTheme.type.caption, textAlign = TextAlign.Center)
                    if (state.version.isNotEmpty()) {
                        Text(
                            stringResource(Res.string.version, state.version),
                            style = LumenTheme.type.caption,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** « KevLumen » en Cormorant, dégradé du spectre qui glisse lentement, halo violet. */
@Composable
private fun GameTitle(size: androidx.compose.ui.unit.TextUnit) {
    val reduced = LocalReducedFx.current
    val shift =
        if (reduced) {
            0f
        } else {
            val tr = rememberInfiniteTransition(label = "titre")
            val v by tr.animateFloat(
                0f,
                1f,
                infiniteRepeatable(tween(SHIMMER_MS, easing = LinearEasing), RepeatMode.Reverse),
                label = "reflet",
            )
            v
        }
    val widthPx = with(LocalDensity.current) { TITLE_WIDTH.toPx() }
    val brush =
        Brush.linearGradient(
            colors = LumenColors.TitleGradient,
            start = Offset(-widthPx * shift, 0f),
            end = Offset(widthPx * (2 - shift), widthPx * GRADIENT_TILT),
            tileMode = TileMode.Mirror,
        )
    Text(
        stringResource(Res.string.app_name),
        style =
            LumenTheme.type.display.copy(
                fontSize = size,
                lineHeight = size,
                brush = brush,
                shadow = Shadow(LumenColors.Accent.copy(alpha = .35f), blurRadius = 28f),
            ),
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
}

/** Rayons de lumière qui se dessinent et s'effacent derrière le titre. */
@Composable
private fun DecorativeBeams() {
    if (LocalReducedFx.current) return
    val beams = remember { TitleBeams() }
    val density = LocalDensity.current.density
    val size = remember { FloatArray(2) }
    val time = rememberFrameTime { dt, _ -> if (size[0] > 0f) beams.step(dt, size[0], size[1], spawn = true) }
    Canvas(Modifier.fillMaxSize()) {
        size[0] = this.size.width
        size[1] = this.size.height
        time.floatValue
        with(beams) { drawBeams(density) }
    }
}

private val SHORT_HEIGHT: Dp = 560.dp
private val TITLE_WIDTH: Dp = 360.dp
private const val SHIMMER_MS = 9000
private const val GRADIENT_TILT = .18f

@Preview
@Composable
private fun TitlePreview() {
    LumenTheme { TitleContent(TitleUiState(version = "1.5.0"), TitleActions({}, {}, {}, {})) }
}
