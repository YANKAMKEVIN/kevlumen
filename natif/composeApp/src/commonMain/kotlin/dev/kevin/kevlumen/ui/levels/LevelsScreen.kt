package dev.kevin.kevlumen.ui.levels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.presentation.levels.ChapterCard
import dev.kevin.kevlumen.presentation.levels.LevelCard
import dev.kevin.kevlumen.presentation.levels.LevelsUiState
import dev.kevin.kevlumen.presentation.levels.LevelsViewModel
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.chapter_a11y
import dev.kevin.kevlumen.resources.chapter_info
import dev.kevin.kevlumen.resources.chapter_title
import dev.kevin.kevlumen.resources.level_in_progress
import dev.kevin.kevlumen.resources.level_locked
import dev.kevin.kevlumen.resources.level_next
import dev.kevin.kevlumen.resources.level_open
import dev.kevin.kevlumen.resources.level_stars
import dev.kevin.kevlumen.resources.levels
import dev.kevin.kevlumen.resources.levels_progress
import dev.kevin.kevlumen.ui.components.LocalUiFeedback
import dev.kevin.kevlumen.ui.components.LumenIcons
import dev.kevin.kevlumen.ui.components.MenuScaffold
import dev.kevin.kevlumen.ui.components.StarRow
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LevelsScreen(vm: LevelsViewModel = koinViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    LevelsContent(state, onOpen = vm::open, onBack = { vm.back() })
}

/** Liste des niveaux (`#select` du jeu web) : progression, puis un bloc par chapitre. */
@Composable
fun LevelsContent(
    state: LevelsUiState,
    onOpen: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val current = state.chapters.firstOrNull { ch -> ch.levels.any { it.current } }?.index ?: 0
    MenuScaffold(stringResource(Res.string.levels), onBack, Modifier.testTag("ecran-niveaux"), chapter = current) {
        Text(
            stringResource(Res.string.levels_progress, state.done, state.total, state.stars),
            style = LumenTheme.type.bodyDim,
            modifier = Modifier.padding(top = Spacing.xs),
        )
        state.chapters.forEach { Chapter(it, onOpen) }
        Spacer(Modifier.height(Spacing.xl))
    }
}

@Composable
private fun Chapter(
    ch: ChapterCard,
    onOpen: (Int) -> Unit,
) {
    val roman = ROMAN.getOrElse(ch.index) { "${ch.index + 1}" }
    val a11y = stringResource(Res.string.chapter_a11y, roman, ch.name, ch.stars, ch.maxStars)
    Column(Modifier.fillMaxWidth().padding(top = Spacing.l)) {
        Row(
            Modifier.fillMaxWidth().clearAndSetSemantics {
                heading()
                contentDescription = a11y
            },
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(stringResource(Res.string.chapter_title, roman, ch.name), style = LumenTheme.type.chapter, modifier = Modifier.weight(1f))
            Text(
                stringResource(Res.string.chapter_info, ch.first + 1, ch.end, ch.stars, ch.maxStars).uppercase(),
                style = LumenTheme.type.overline,
                modifier = Modifier.padding(bottom = Spacing.xs),
            )
        }
        HorizontalDivider(
            Modifier.padding(top = Spacing.xs, bottom = Spacing.m),
            thickness = Dimens.border,
            color = LumenColors.Accent.copy(alpha = .12f),
        )
        LevelGrid(ch.levels, onOpen)
    }
}

/** Grille de cases d'au moins 70 dp (`repeat(auto-fill, minmax(70px, 1fr))`). */
@Composable
private fun LevelGrid(
    levels: List<LevelCard>,
    onOpen: (Int) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = GRID_GAP
        val cols = ((maxWidth + gap) / (Dimens.levelCell + gap)).toInt().coerceAtLeast(1)
        val cell: Dp = (maxWidth - gap * (cols - 1)) / cols
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            levels.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { LevelButton(it, cell, onOpen) }
                }
            }
        }
    }
}

@Composable
private fun LevelButton(
    card: LevelCard,
    size: Dp,
    onOpen: (Int) -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val shape = RoundedCornerShape(Dimens.levelRadius)
    val n = card.index + 1
    val desc =
        if (!card.unlocked) {
            stringResource(Res.string.level_locked, n)
        } else {
            stringResource(Res.string.level_open, n, card.name) +
                (if (card.stars > 0) pluralStringResource(Res.plurals.level_stars, card.stars, card.stars) else "") +
                (if (card.inProgress) stringResource(Res.string.level_in_progress) else "") +
                (if (card.current) stringResource(Res.string.level_next) else "")
        }
    val border =
        when {
            card.current -> LumenColors.Current
            card.stars > 0 -> LumenColors.Gold.copy(alpha = .45f)
            else -> LumenColors.Line
        }
    val open = {
        feedback()
        onOpen(card.index)
    }
    Column(
        Modifier
            .width(size)
            .aspectRatio(1f)
            .alpha(if (card.unlocked) 1f else LOCKED_ALPHA)
            .clip(shape)
            .background(if (card.stars > 0) LumenColors.Gold.copy(alpha = .06f) else LumenColors.GlassLight)
            .border(if (card.current) 1.5.dp else Dimens.border, border, shape)
            .clickable(enabled = card.unlocked, onClick = open)
            .clearAndSetSemantics {
                testTag = "niveau-${card.index}"
                contentDescription = desc
                role = Role.Button
                if (card.unlocked) {
                    onClick {
                        open()
                        true
                    }
                } else {
                    disabled()
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (card.unlocked) {
            Text("$n", style = LumenTheme.type.levelNumber)
            if (card.stars > 0) {
                StarRow(card.stars, Dimens.star, 1.dp, Modifier.padding(top = Spacing.xxs))
            } else if (card.inProgress) {
                Spacer(
                    Modifier
                        .padding(top = Spacing.xs)
                        .size(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(LumenColors.Accent),
                )
            } else {
                Spacer(Modifier.height(Dimens.star + Spacing.xxs))
            }
        } else {
            Icon(LumenIcons.Lock, contentDescription = null, tint = LumenColors.Dim, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** Chiffres romains des chapitres. */
private val ROMAN = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")
private val GRID_GAP = 10.dp
private const val LOCKED_ALPHA = .33f

@Preview
@Composable
private fun LevelsPreview() {
    LumenTheme { LevelsContent(LevelsViewModel.stateOf(Progress(done = mapOf(0 to 3, 1 to 2, 2 to 1))), {}, {}) }
}
