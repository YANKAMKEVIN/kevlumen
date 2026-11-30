package dev.kevin.kevlumen.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing

/** Bouton en pilule de verre (`.btn` du jeu web) ; [main] : verre irisé du bouton principal. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    main: Boolean = false,
    compact: Boolean = false,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f)
    val fill =
        if (main) {
            Brush.horizontalGradient(
                LumenColors.MainButton,
            )
        } else {
            Brush.horizontalGradient(listOf(LumenColors.GlassLight, LumenColors.GlassLight))
        }
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.defaultMinSize(minWidth = Dimens.buttonMinWidth, minHeight = if (compact) Dimens.chipHeight else Dimens.buttonHeight)
                .clip(CircleShape)
                .background(fill)
                .border(Dimens.border, if (main) LumenColors.Faint else LumenColors.LineStrong, CircleShape)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                    feedback()
                    onClick()
                }.padding(horizontal = Spacing.xl, vertical = if (compact) Spacing.s else Spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = LumenTheme.type.button, textAlign = TextAlign.Center)
    }
}

private const val PRESSED_SCALE = 0.96f
