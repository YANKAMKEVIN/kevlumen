package dev.kevin.kevlumen.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevlumen.ui.theme.LumenColors

/** Trois étoiles, [lit] allumées (les autres en filigrane : la forme pleine ou vide se voit sans la couleur). */
@Composable
fun StarRow(
    lit: Int,
    size: Dp,
    spacing: Dp,
    modifier: Modifier = Modifier,
) {
    Row(modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(spacing)) {
        repeat(MAX_STARS) { k ->
            Icon(
                LumenIcons.Star,
                contentDescription = null,
                tint = if (k < lit) LumenColors.Gold else LumenColors.Gold.copy(alpha = OFF_ALPHA),
                modifier = Modifier.size(size),
            )
        }
    }
}

private const val MAX_STARS = 3
private const val OFF_ALPHA = 0.2f
