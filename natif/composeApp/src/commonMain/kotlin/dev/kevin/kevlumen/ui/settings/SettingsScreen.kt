package dev.kevin.kevlumen.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevlumen.presentation.settings.SettingsUiState
import dev.kevin.kevlumen.presentation.settings.SettingsViewModel
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.cancel
import dev.kevin.kevlumen.resources.color_marks
import dev.kevin.kevlumen.resources.color_marks_info
import dev.kevin.kevlumen.resources.follow_system
import dev.kevin.kevlumen.resources.haptics
import dev.kevin.kevlumen.resources.music
import dev.kevin.kevlumen.resources.percent
import dev.kevin.kevlumen.resources.reduced_fx
import dev.kevin.kevlumen.resources.reduced_fx_info
import dev.kevin.kevlumen.resources.reduced_fx_system
import dev.kevin.kevlumen.resources.reset_confirm
import dev.kevin.kevlumen.resources.reset_done
import dev.kevin.kevlumen.resources.reset_progress
import dev.kevin.kevlumen.resources.reset_question
import dev.kevin.kevlumen.resources.settings
import dev.kevin.kevlumen.resources.sfx
import dev.kevin.kevlumen.resources.sound
import dev.kevin.kevlumen.resources.state_off
import dev.kevin.kevlumen.resources.state_on
import dev.kevin.kevlumen.ui.components.LocalUiFeedback
import dev.kevin.kevlumen.ui.components.MenuScaffold
import dev.kevin.kevlumen.ui.components.PillButton
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

/** Actions de l'écran des réglages. */
@Suppress("LongParameterList")
class SettingsActions(
    val sound: (Boolean) -> Unit,
    val music: (Double) -> Unit,
    val sfx: (Double) -> Unit,
    val previewSfx: () -> Unit,
    val haptics: (Boolean) -> Unit,
    val reducedFx: (Boolean) -> Unit,
    val followSystem: () -> Unit,
    val colorMarks: (Boolean) -> Unit,
    val askReset: () -> Unit,
    val cancelReset: () -> Unit,
    val confirmReset: () -> Unit,
    val back: () -> Unit,
)

@Composable
fun SettingsScreen(vm: SettingsViewModel = koinViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    SettingsContent(
        state,
        SettingsActions(
            vm::setSound,
            vm::setMusic,
            vm::setSfx,
            vm::previewSfx,
            vm::setHaptics,
            vm::setReducedFx,
            vm::followSystemFx,
            vm::setColorMarks,
            vm::askReset,
            vm::cancelReset,
            vm::confirmReset,
            { vm.back() },
        ),
    )
}

/** Réglages : son, volumes, vibrations, effets réduits, effacement de la progression (en deux temps). */
@Composable
fun SettingsContent(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    MenuScaffold(stringResource(Res.string.settings), actions.back, Modifier.testTag("ecran-reglages"), maxWidth = Dimens.cardMaxWidth) {
        Group {
            Toggle(stringResource(Res.string.sound), state.sound, "son", actions.sound)
            Volume(stringResource(Res.string.music), state.music, "musique", enabled = state.sound, onChange = actions.music)
            Volume(
                stringResource(Res.string.sfx),
                state.sfx,
                "effets",
                enabled = state.sound,
                onChange = actions.sfx,
                onDone = actions.previewSfx,
            )
        }
        Group {
            Toggle(stringResource(Res.string.haptics), state.haptics, "vibrations", actions.haptics)
        }
        Group {
            Toggle(stringResource(Res.string.color_marks), state.colorMarks, "symboles", actions.colorMarks)
            Text(stringResource(Res.string.color_marks_info), style = LumenTheme.type.caption, modifier = Modifier.fillMaxWidth())
        }
        Group {
            Toggle(stringResource(Res.string.reduced_fx), state.reducedFx, "effets-reduits", actions.reducedFx)
            Text(stringResource(Res.string.reduced_fx_info), style = LumenTheme.type.caption, modifier = Modifier.fillMaxWidth())
            if (state.followsSystem) {
                Text(
                    stringResource(Res.string.reduced_fx_system),
                    style = LumenTheme.type.caption,
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs),
                )
            } else {
                PillButton(
                    stringResource(Res.string.follow_system),
                    actions.followSystem,
                    Modifier.padding(top = Spacing.s).testTag("suivre-systeme"),
                    compact = true,
                )
            }
        }
        ResetBlock(state, actions)
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Column(
        Modifier
            .padding(top = Spacing.l)
            .fillMaxWidth()
            .background(LumenColors.Card, shape)
            .border(Dimens.border, LumenColors.Line, shape)
            .padding(horizontal = Spacing.xl, vertical = Spacing.m),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) { content() }
}

@Composable
private fun ResetBlock(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    Column(Modifier.fillMaxWidth().padding(top = Spacing.xl, bottom = Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            state.confirmReset -> {
                Text(
                    stringResource(Res.string.reset_question),
                    style = LumenTheme.type.body.copy(color = LumenColors.Danger),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Row(Modifier.padding(top = Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    PillButton(
                        stringResource(Res.string.cancel),
                        actions.cancelReset,
                        Modifier.testTag("annuler-effacement"),
                        compact = true,
                    )
                    PillButton(
                        stringResource(Res.string.reset_confirm),
                        actions.confirmReset,
                        Modifier.testTag("confirmer-effacement"),
                        compact = true,
                    )
                }
            }
            else -> {
                if (state.resetDone) {
                    Text(
                        stringResource(Res.string.reset_done),
                        style = LumenTheme.type.bodyDim,
                        modifier = Modifier.padding(bottom = Spacing.m).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                PillButton(stringResource(Res.string.reset_progress), actions.askReset, Modifier.testTag("effacer"), compact = true)
            }
        }
    }
}

/** Curseur de volume ; la valeur n'est enregistrée qu'au relâcher (une écriture, pas une par pixel). */
@Composable
private fun Volume(
    label: String,
    value: Double,
    tag: String,
    enabled: Boolean,
    onChange: (Double) -> Unit,
    onDone: () -> Unit = {},
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: value.toFloat()
    val pct = (shown * PERCENT).roundToInt()
    val pctText = stringResource(Res.string.percent, pct)
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = LumenTheme.type.body, modifier = Modifier.weight(1f))
            Text(pctText, style = LumenTheme.type.caption)
        }
        Slider(
            value = shown,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onChange(it.toDouble()) }
                dragging = null
                onDone()
            },
            enabled = enabled,
            valueRange = 0f..1f,
            steps = STEPS,
            colors =
                SliderDefaults.colors(
                    thumbColor = LumenColors.Ink,
                    activeTrackColor = LumenColors.Accent,
                    inactiveTrackColor = LumenColors.LineStrong,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
            modifier =
                Modifier.testTag("curseur-$tag").semantics {
                    contentDescription = label
                    stateDescription = pctText
                },
        )
    }
}

@Composable
private fun Toggle(
    label: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val stateText = stringResource(if (checked) Res.string.state_on else Res.string.state_off)
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch) {
                feedback()
                onChange(it)
            }.semantics { stateDescription = stateText }
            .padding(vertical = Spacing.xs)
            .testTag("interrupteur-$tag"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(label, style = LumenTheme.type.body, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = LumenColors.Night,
                    checkedTrackColor = LumenColors.Accent,
                    uncheckedThumbColor = LumenColors.Dim,
                    uncheckedTrackColor = LumenColors.GlassLight,
                    uncheckedBorderColor = LumenColors.LineStrong,
                ),
        )
    }
}

/** Crans de 5 %. */
private const val STEPS = 19
private const val PERCENT = 100

@Preview
@Composable
private fun SettingsPreview() {
    LumenTheme {
        SettingsContent(
            SettingsUiState(confirmReset = true, followsSystem = false),
            SettingsActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
        )
    }
}
