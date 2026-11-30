package dev.kevin.kevlumen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : nuit violette, typographie embarquée, Material 3 pour les composants système. */
@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    val scheme =
        darkColorScheme(
            primary = LumenColors.Accent,
            onPrimary = LumenColors.Night,
            secondary = LumenColors.Gold,
            background = LumenColors.Night,
            onBackground = LumenColors.Ink,
            surface = LumenColors.Night2,
            onSurface = LumenColors.Ink,
            surfaceVariant = LumenColors.Card,
            onSurfaceVariant = LumenColors.Dim,
            outline = LumenColors.Line,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalLumenTypography provides lumenTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `LumenTheme.type.title`. */
object LumenTheme {
    val type: LumenTypography
        @Composable @ReadOnlyComposable
        get() = LocalLumenTypography.current
}
