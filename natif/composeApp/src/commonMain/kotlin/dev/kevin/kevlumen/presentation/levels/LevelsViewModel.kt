package dev.kevin.kevlumen.presentation.levels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.progress.Progression
import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Un niveau dans la liste : étoiles gagnées (0 : pas encore réussi), ouvert, niveau à jouer ensuite. */
data class LevelCard(
    val index: Int,
    val name: String,
    val stars: Int,
    val unlocked: Boolean,
    val current: Boolean,
    val inProgress: Boolean,
)

data class ChapterCard(
    val index: Int,
    val name: String,
    val first: Int,
    val end: Int,
    val stars: Int,
    val maxStars: Int,
    val levels: List<LevelCard>,
)

data class LevelsUiState(
    val done: Int,
    val total: Int,
    val stars: Int,
    val chapters: List<ChapterCard>,
)

/** Liste des niveaux par chapitre (portage de openSelect du jeu web). */
class LevelsViewModel(
    observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    val state: StateFlow<LevelsUiState> =
        observeProgress()
            .map(::stateOf)
            .stateIn(viewModelScope, SharingStarted.Eagerly, stateOf(observeProgress().value))

    fun open(level: Int) {
        val card =
            state.value.chapters
                .flatMap { it.levels }
                .getOrNull(level) ?: return
        if (card.unlocked) navigator.play(level)
    }

    fun back() = navigator.back()

    companion object {
        fun stateOf(p: Progress): LevelsUiState {
            val count = Levels.COUNT
            val mu = Progression.maxUnlocked(p, count)
            val nu = Progression.nextUnfinished(p, count)
            val t = Progression.totals(p)
            val chapters =
                Levels.CHAPTERS.mapIndexed { ci, ch ->
                    val levels =
                        ch.levels.map { i ->
                            LevelCard(i, Levels.ALL[i].name, p.done[i] ?: 0, i <= mu, i == nu, p.parties.containsKey(i))
                        }
                    ChapterCard(ci, ch.name, ch.first, ch.end, levels.sumOf { it.stars }, levels.size * MAX_STARS, levels)
                }
            return LevelsUiState(t.done, count, t.stars, chapters)
        }

        private const val MAX_STARS = 3
    }
}
