package dev.kevin.kevlumen.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing

/** Bulle d'aide du niveau (`#tip`) : s'efface à demi dès que le joueur joue (sauf aux premiers niveaux). */
@Composable
fun TipBubble(
    text: String,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
) {
    val alpha by animateFloatAsState(if (dimmed) DIM_ALPHA else 1f, tween(FADE_MS))
    val shape = RoundedCornerShape(Dimens.tipRadius)
    Text(
        text,
        style = LumenTheme.type.bodyDim.copy(color = LumenColors.Ink),
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .widthIn(max = Dimens.tipMaxWidth)
                .alpha(alpha)
                .background(LumenColors.Glass, shape)
                .border(Dimens.border, LumenColors.Line, shape)
                .padding(horizontal = Spacing.l, vertical = Spacing.s + Spacing.xxs)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private const val DIM_ALPHA = 0.55f
private const val FADE_MS = 500
