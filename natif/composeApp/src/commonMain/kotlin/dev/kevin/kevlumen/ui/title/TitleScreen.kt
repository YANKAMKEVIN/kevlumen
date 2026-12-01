package dev.kevin.kevlumen.ui.title

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevlumen.presentation.title.TitleUiState
import dev.kevin.kevlumen.presentation.title.TitleViewModel
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.app_name
import dev.kevin.kevlumen.resources.free_hints
import dev.kevin.kevlumen.resources.how_to_play
import dev.kevin.kevlumen.resources.levels
import dev.kevin.kevlumen.resources.play_again
import dev.kevin.kevlumen.resources.play_level
import dev.kevin.kevlumen.resources.settings
import dev.kevin.kevlumen.resources.streak_days
import dev.kevin.kevlumen.resources.streak_keep
import dev.kevin.kevlumen.resources.streak_today
import dev.kevin.kevlumen.resources.tagline
import dev.kevin.kevlumen.resources.version
import dev.kevin.kevlumen.ui.board.TitleBeams
import dev.kevin.kevlumen.ui.board.rememberFrameTime
import dev.kevin.kevlumen.ui.components.GlassIconButton
import dev.kevin.kevlumen.ui.components.LocalReducedFx
import dev.kevin.kevlumen.ui.components.LumenIcons
import dev.kevin.kevlumen.ui.components.MotesLayer
import dev.kevin.kevlumen.ui.components.PillButton
import dev.kevin.kevlumen.ui.components.TitleBackdrop
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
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
 * Écran titre : affiche peinte, rayons décoratifs, « KevLumen » aux couleurs du spectre, puis un seul gros
 * bouton, « Niveau N », centré aux trois quarts de la hauteur (sous le pouce). Les autres écrans sont de
 * petites icônes légendées dessous. Téléphone couché, tout se resserre en une colonne qui défile.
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
                if (maxHeight < SHORT_HEIGHT) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
                    ) {
                        TitleHeader(state, 64.sp)
                        PlayButton(state, actions.play, compact = true)
                        SecondaryRow(actions)
                    }
                } else {
                    val thumb = maxHeight * THUMB_LINE
                    Column(
                        Modifier
                            .align(
                                Alignment.TopCenter,
                            ).fillMaxWidth()
                            .padding(top = maxHeight * HEADER_TOP, start = Spacing.l, end = Spacing.l),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { TitleHeader(state, 84.sp) }
                    PlayButton(state, actions.play, Modifier.align(Alignment.TopCenter).offset(y = thumb - Dimens.mainButtonHeight / 2))
                    SecondaryRow(
                        actions,
                        Modifier.align(Alignment.TopCenter).offset(y = thumb + Dimens.mainButtonHeight / 2 + Spacing.xl),
                    )
                    if (state.version.isNotEmpty()) {
                        Text(
                            stringResource(Res.string.version, state.version),
                            style = LumenTheme.type.caption,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.s),
                        )
                    }
                }
            }
        }
    }
}

/** Titre, accroche et, s'il y en a, série quotidienne et indices offerts. */
@Composable
private fun TitleHeader(
    state: TitleUiState,
    size: TextUnit,
) {
    GameTitle(size)
    Text(
        stringResource(Res.string.tagline).uppercase(),
        style = LumenTheme.type.tagline,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = Spacing.s),
    )
    if (state.streak > 0 || state.freeHints > 0) StreakChip(state, Modifier.padding(top = Spacing.l))
}

/** Le bouton principal : « Niveau N » (le premier pas encore réussi), ou « Rejouer » quand tout est fini. */
@Composable
private fun PlayButton(
    state: TitleUiState,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val label = if (state.finished) stringResource(Res.string.play_again) else stringResource(Res.string.play_level, state.next + 1)
    PillButton(label, onPlay, modifier.testTag("jouer"), main = true, compact = compact)
}

/** Les autres écrans : trois icônes légendées de 48 dp. */
@Composable
private fun SecondaryRow(
    actions: TitleActions,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.xxl)) {
        SecondaryButton(LumenIcons.Levels, stringResource(Res.string.levels), "niveaux", actions.levels)
        SecondaryButton(LumenIcons.Help, stringResource(Res.string.how_to_play), "aide", actions.help)
        SecondaryButton(LumenIcons.Settings, stringResource(Res.string.settings), "reglages", actions.settings)
    }
}

@Composable
private fun SecondaryButton(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        GlassIconButton(icon, label, onClick, Modifier.testTag(tag))
        Text(label, style = LumenTheme.type.caption, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
    }
}

/** Série quotidienne et indices offerts, en une pastille de verre sous l'accroche. */
@Composable
private fun StreakChip(
    state: TitleUiState,
    modifier: Modifier = Modifier,
) {
    val parts = ArrayList<String>()
    if (state.streak > 0) parts += pluralStringResource(Res.plurals.streak_days, state.streak, state.streak)
    if (state.freeHints > 0) parts += pluralStringResource(Res.plurals.free_hints, state.freeHints, state.freeHints)
    val detail =
        when {
            state.streak == 0 -> ""
            state.playedToday -> stringResource(Res.string.streak_today)
            else -> stringResource(Res.string.streak_keep)
        }
    val shape = RoundedCornerShape(Dimens.tipRadius)
    Column(
        modifier
            .background(LumenColors.Glass, shape)
            .border(Dimens.border, LumenColors.Line, shape)
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
            .testTag("serie"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (state.streak > 0) {
                Icon(LumenIcons.Flame, contentDescription = null, tint = LumenColors.Gold, modifier = Modifier.size(Dimens.icon))
            }
            Text(parts.joinToString(" · "), style = LumenTheme.type.body.copy(color = LumenColors.Gold), textAlign = TextAlign.Center)
        }
        if (detail.isNotEmpty()) Text(detail, style = LumenTheme.type.caption, textAlign = TextAlign.Center)
    }
}

/** « KevLumen » en Cormorant, dégradé du spectre qui glisse lentement, halo violet. */
@Composable
private fun GameTitle(size: TextUnit) {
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

/** Le centre du bouton principal, en part de la hauteur : la zone du pouce (72 à 79 %). */
private const val THUMB_LINE = .75f
private const val HEADER_TOP = .13f
private val TITLE_WIDTH: Dp = 360.dp
private const val SHIMMER_MS = 9000
private const val GRADIENT_TILT = .18f

@Preview
@Composable
private fun TitlePreview() {
    LumenTheme { TitleContent(TitleUiState(next = 6, streak = 3, freeHints = 2, version = "1.5.0"), TitleActions({}, {}, {}, {})) }
}
