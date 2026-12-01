package dev.kevin.kevlumen.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevlumen.domain.progress.ChestProgress
import dev.kevin.kevlumen.domain.progress.Performance
import dev.kevin.kevlumen.presentation.game.WinInfo
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.chest_a11y
import dev.kevin.kevlumen.resources.chest_full_a11y
import dev.kevin.kevlumen.resources.chest_in
import dev.kevin.kevlumen.resources.chest_opened
import dev.kevin.kevlumen.resources.levels
import dev.kevin.kevlumen.resources.next_level
import dev.kevin.kevlumen.resources.perf_helped
import dev.kevin.kevlumen.resources.perf_one_hint
import dev.kevin.kevlumen.resources.perf_perfect
import dev.kevin.kevlumen.resources.perf_unaided
import dev.kevin.kevlumen.resources.streak_gift
import dev.kevin.kevlumen.resources.win_0
import dev.kevin.kevlumen.resources.win_1
import dev.kevin.kevlumen.resources.win_2
import dev.kevin.kevlumen.resources.win_3
import dev.kevin.kevlumen.resources.win_4
import dev.kevin.kevlumen.resources.win_5
import dev.kevin.kevlumen.resources.win_6
import dev.kevin.kevlumen.resources.win_7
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
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Titres de victoire, tirés à tour de rôle (autant que `GameViewModel.WIN_TITLES`). */
private val TITLES =
    listOf(
        Res.string.win_0,
        Res.string.win_1,
        Res.string.win_2,
        Res.string.win_3,
        Res.string.win_4,
        Res.string.win_5,
        Res.string.win_6,
        Res.string.win_7,
    )

/**
 * Écran de victoire : titre variable, étoiles qui s'allument une à une, phrase qui nomme ce que le joueur
 * a réussi, coups joués, prochain coffre. Les éléments entrent en file, un toutes les 300 ms. Le bouton
 * « Niveau suivant » est le seul en couleur d'action, centré aux trois quarts de la hauteur ; il est
 * touchable dès l'ouverture (la célébration ne bloque jamais).
 */
@Composable
fun WinOverlay(
    level: Int,
    win: WinInfo,
    onNext: () -> Unit,
    onLevels: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(if (win.last) Res.string.win_last else TITLES[win.titleIndex.coerceIn(0, TITLES.lastIndex)])
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xE60A0818), Color(0xF507060F))))
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics { paneTitle = title }
            .testTag("victoire"),
    ) {
        // Bas de page : le bouton principal a son centre à 75 % de la hauteur, le bouton discret dessous.
        val below = Spacing.s + Dimens.buttonHeight
        val bottomGap = (maxHeight * (1f - THUMB_LINE) - Dimens.mainButtonHeight / 2 - below).coerceAtLeast(Spacing.l)
        Column(
            Modifier.fillMaxSize().padding(horizontal = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                WinSummary(level, win, title)
            }
            if (!win.last) {
                PillButton(stringResource(Res.string.next_level), onNext, Modifier.testTag("suivant"), main = true)
                Spacer(Modifier.height(Spacing.s))
            }
            PillButton(stringResource(Res.string.levels), onLevels, Modifier.testTag("vers-niveaux"))
            Spacer(Modifier.height(bottomGap))
        }
    }
}

/** Le haut de l'écran de victoire, élément par élément. */
@Composable
private fun WinSummary(
    level: Int,
    win: WinInfo,
    title: String,
) {
    var info = pluralStringResource(Res.plurals.win_moves, win.moves, level + 1, win.moves)
    if (win.hints > 0) info += pluralStringResource(Res.plurals.win_hints, win.hints, win.hints)
    if (win.last) info += " " + stringResource(Res.string.win_end)
    val starsText = pluralStringResource(Res.plurals.win_stars, win.stars, win.stars)
    Entrance(0) {
        Text(
            title,
            style =
                LumenTheme.type.title.copy(
                    fontSize = LumenTheme.type.display.fontSize * TITLE_SCALE,
                    lineHeight = LumenTheme.type.display.fontSize * (TITLE_SCALE * TITLE_LEADING),
                ),
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
    }
    Entrance(1) {
        WinStars(win.stars, Modifier.padding(vertical = Spacing.m).clearAndSetSemantics { contentDescription = starsText })
    }
    Entrance(2) {
        Text(
            stringResource(performanceText(win.performance)),
            style = LumenTheme.type.phrase,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("phrase-victoire"),
        )
    }
    Entrance(3) {
        Text(info, style = LumenTheme.type.bodyDim, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Spacing.xs))
    }
    Entrance(4) { Rewards(win) }
}

private fun performanceText(p: Performance) =
    when (p) {
        Performance.PERFECT -> Res.string.perf_perfect
        Performance.UNAIDED -> Res.string.perf_unaided
        Performance.ONE_HINT -> Res.string.perf_one_hint
        Performance.HELPED -> Res.string.perf_helped
    }

/** Ce que la victoire rapporte : coffre ouvert ou cadeau de série, puis la jauge du prochain coffre. */
@Composable
private fun Rewards(win: WinInfo) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = Spacing.l)) {
        val gift =
            when {
                win.hintsGained <= 0 -> null
                win.chestOpened -> pluralStringResource(Res.plurals.chest_opened, win.hintsGained, win.hintsGained)
                else -> pluralStringResource(Res.plurals.streak_gift, win.hintsGained, win.hintsGained, win.streak)
            }
        if (gift != null) {
            Text(
                gift,
                style = LumenTheme.type.phrase,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = Spacing.s).testTag("cadeau"),
            )
        }
        // Coffre tout juste ouvert : la jauge se remplit jusqu'au bout, le compte du suivant attendra.
        win.chest?.let { ChestBar(it, opened = win.chestOpened) }
    }
}

/** Jauge du prochain coffre : la prochaine récompense est visible au moment de la victoire. */
@Composable
private fun ChestBar(
    chest: ChestProgress,
    opened: Boolean,
) {
    val label = pluralStringResource(Res.plurals.chest_in, chest.remaining, chest.remaining)
    val spoken =
        if (opened) stringResource(Res.string.chest_full_a11y) else stringResource(Res.string.chest_a11y, chest.filled, chest.size)
    val reduced = LocalReducedFx.current
    val target = if (opened) 1f else chest.filled.toFloat() / chest.size
    val fill = remember { Animatable(if (reduced) target else 0f) }
    LaunchedEffect(target) { fill.animateTo(target, tween(if (reduced) 0 else CHEST_FILL_MS)) }
    Column(
        Modifier.clearAndSetSemantics { contentDescription = "$label. $spoken" }.testTag("coffre"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Box(
                Modifier
                    .width(Dimens.chestBarWidth)
                    .height(Dimens.chestBarHeight)
                    .clip(CircleShape)
                    .background(LumenColors.LineStrong),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fill.value.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(LumenColors.Gold),
                )
            }
            Icon(LumenIcons.Chest, contentDescription = null, tint = LumenColors.Gold, modifier = Modifier.size(Dimens.chestIcon))
        }
        Text(label, style = LumenTheme.type.caption, textAlign = TextAlign.Center)
    }
}

/** Entrée en file : l'élément [order] apparaît [order] × 300 ms après l'ouverture, en glissant vers le haut. */
@Composable
private fun Entrance(
    order: Int,
    content: @Composable () -> Unit,
) {
    val reduced = LocalReducedFx.current
    val shown = remember { Animatable(if (reduced) 1f else 0f) }
    val rise = with(LocalDensity.current) { ENTRANCE_RISE.toPx() }
    LaunchedEffect(Unit) {
        if (!reduced) {
            delay(order * ENTRANCE_STEP_MS)
            shown.animateTo(1f, tween(ENTRANCE_MS))
        }
    }
    Box(
        Modifier.graphicsLayer {
            alpha = shown.value
            translationY = (1f - shown.value) * rise
        },
        contentAlignment = Alignment.Center,
    ) { content() }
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
                    delay(ENTRANCE_STEP_MS + k * STAR_DELAY_MS)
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
private const val TITLE_LEADING = 1.16f

/** Centre du bouton principal, en part de la hauteur (zone du pouce : 72 à 79 %). */
private const val THUMB_LINE = .75f
private const val ENTRANCE_STEP_MS = 300L
private const val ENTRANCE_MS = 260
private const val CHEST_FILL_MS = 700
private val ENTRANCE_RISE: Dp = 14.dp
