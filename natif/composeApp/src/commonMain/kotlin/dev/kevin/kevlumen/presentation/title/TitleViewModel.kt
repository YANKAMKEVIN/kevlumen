package dev.kevin.kevlumen.presentation.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.progress.Progression
import dev.kevin.kevlumen.domain.progress.RewardRules
import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kevlumen.presentation.navigation.AppNavigator
import dev.kevin.kevlumen.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class TitleUiState(
    /** Niveau que « Jouer » lance : le premier pas encore réussi. */
    val next: Int = 0,
    /** Une partie est déjà commencée (niveaux réussis ou partie en cours). */
    val started: Boolean = false,
    /** Tous les niveaux sont réussis : le bouton principal propose de rejouer. */
    val finished: Boolean = false,
    /** Série quotidienne en cours (0 : aucune), et si un niveau a déjà été réussi aujourd'hui. */
    val streak: Int = 0,
    val playedToday: Boolean = false,
    /** Indices offerts en réserve. */
    val freeHints: Int = 0,
    val version: String = "",
    val reducedFx: Boolean = false,
)

class TitleViewModel(
    observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
    private val config: AppConfig,
) : ViewModel() {
    private fun stateOf(p: Progress) =
        TitleUiState(
            next = Progression.nextUnfinished(p, Levels.COUNT),
            started = p.done.isNotEmpty() || p.parties.isNotEmpty(),
            finished = p.done.size >= Levels.COUNT,
            streak = RewardRules.currentStreak(p.streak, config.today()),
            playedToday = RewardRules.playedToday(p.streak, config.today()),
            freeHints = p.rewards.freeHints,
            version = config.version,
            reducedFx = p.settings.reducedFx ?: config.systemReducedMotion,
        )

    val state: StateFlow<TitleUiState> =
        observeProgress()
            .map(::stateOf)
            .stateIn(viewModelScope, SharingStarted.Eagerly, stateOf(observeProgress().value))

    fun play() = navigator.play(state.value.next)

    fun levels() = navigator.open(Route.Levels)

    fun help() = navigator.open(Route.Help)

    fun settings() = navigator.open(Route.Settings)
}
