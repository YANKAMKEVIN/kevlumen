package dev.kevin.kevlumen.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevlumen.domain.model.Settings
import dev.kevin.kevlumen.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevlumen.domain.usecase.ResetProgressUseCase
import dev.kevin.kevlumen.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kevlumen.presentation.feedback.GameFeedback
import dev.kevin.kevlumen.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SettingsUiState(
    val sound: Boolean = true,
    val music: Double = 0.5,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
    /** Effets réduits en vigueur, et s'ils suivent le réglage du système. */
    val reducedFx: Boolean = false,
    val followsSystem: Boolean = true,
    val colorMarks: Boolean = true,
    /** Effacement de la progression : deux étapes (demande, confirmation). */
    val confirmReset: Boolean = false,
    val resetDone: Boolean = false,
)

@Suppress("LongParameterList")
class SettingsViewModel(
    observeProgress: ObserveProgressUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val resetProgress: ResetProgressUseCase,
    private val feedback: GameFeedback,
    private val config: AppConfig,
    private val navigator: AppNavigator,
) : ViewModel() {
    private data class ResetStep(
        val confirm: Boolean = false,
        val done: Boolean = false,
    )

    private val reset = MutableStateFlow(ResetStep())

    private fun stateOf(
        s: Settings,
        r: ResetStep,
    ) = SettingsUiState(
        sound = s.sound,
        music = s.music,
        sfx = s.sfx,
        haptics = s.haptics,
        reducedFx = s.reducedFx ?: config.systemReducedMotion,
        followsSystem = s.reducedFx == null,
        colorMarks = s.colorMarks,
        confirmReset = r.confirm,
        resetDone = r.done,
    )

    val state: StateFlow<SettingsUiState> =
        combine(observeProgress(), reset) { p, r -> stateOf(p.settings, r) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, stateOf(observeProgress().value.settings, ResetStep()))

    fun setSound(on: Boolean) {
        updateSettings { it.copy(sound = on) }
    }

    fun setMusic(v: Double) {
        updateSettings { it.copy(music = v.coerceIn(0.0, 1.0)) }
    }

    /** Volume des effets ; l'effet est joué pour l'entendre (au relâcher du curseur). */
    fun setSfx(v: Double) {
        updateSettings { it.copy(sfx = v.coerceIn(0.0, 1.0)) }
    }

    fun previewSfx() = feedback.rotate()

    fun setHaptics(on: Boolean) {
        updateSettings { it.copy(haptics = on) }
        feedback.ui()
    }

    fun setReducedFx(on: Boolean) {
        updateSettings { it.copy(reducedFx = on) }
    }

    fun setColorMarks(on: Boolean) {
        updateSettings { it.copy(colorMarks = on) }
    }

    /** Revient au réglage du système pour les effets réduits. */
    fun followSystemFx() {
        updateSettings { it.copy(reducedFx = null) }
    }

    /** Effacer la progression : premier appui, demande de confirmation ; second, effacement. */
    fun askReset() {
        reset.value = ResetStep(confirm = true)
    }

    fun cancelReset() {
        reset.value = ResetStep()
    }

    fun confirmReset() {
        resetProgress()
        reset.value = ResetStep(done = true)
    }

    fun back() = navigator.back()
}
