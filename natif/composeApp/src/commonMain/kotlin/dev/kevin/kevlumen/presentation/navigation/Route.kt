package dev.kevin.kevlumen.presentation.navigation

/** Les écrans du jeu. */
sealed interface Route {
    data object Title : Route

    data object Levels : Route

    data object Help : Route

    data object Settings : Route

    data class Game(
        val level: Int,
    ) : Route
}

/** Une entrée de la pile : un écran et son identifiant unique (durée de vie de ses ViewModels). */
data class Entry(
    val id: Long,
    val route: Route,
)
