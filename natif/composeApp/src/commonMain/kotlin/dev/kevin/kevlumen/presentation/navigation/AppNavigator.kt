package dev.kevin.kevlumen.presentation.navigation

import dev.kevin.kit.navigation.BackStack
import kotlinx.coroutines.flow.StateFlow

/**
 * Navigation du jeu, en Kotlin pur. Une partie se joue toujours au-dessus de la liste des niveaux,
 * comme dans le jeu web : le bouton « Niveaux » de la barre, le retour système et « Niveaux » de
 * l'écran de victoire y ramènent ; au titre, le retour laisse le système fermer l'appli.
 */
class AppNavigator {
    private var nextId = 0L
    private val stack = BackStack(entry(Route.Title))

    val entries: StateFlow<List<Entry>> = stack.stack

    val current: Route get() = stack.current.route

    val lastWasPop: Boolean get() = stack.lastWasPop

    val canGoBack: Boolean get() = stack.canPop

    fun open(route: Route) = stack.push(entry(route))

    /** Remplace l'écran courant (le niveau suivant remplace le précédent). */
    fun replace(route: Route) = stack.replaceTop(entry(route))

    /** Revient au titre, puis ouvre éventuellement des écrans. */
    fun home(vararg then: Route) = stack.resetTo(*then.map(::entry).toTypedArray())

    /** Lance un niveau par-dessus la liste des niveaux. */
    fun play(level: Int) {
        when (current) {
            Route.Levels -> open(Route.Game(level))
            is Route.Game -> replace(Route.Game(level))
            else -> home(Route.Levels, Route.Game(level))
        }
    }

    /** Quitte la partie pour la liste des niveaux. */
    fun levels() {
        if (current is Route.Game && stack.stack.value
                .dropLast(1)
                .lastOrNull()
                ?.route == Route.Levels
        ) {
            back()
        } else {
            home(Route.Levels)
        }
    }

    fun back(): Boolean = stack.pop()

    private fun entry(route: Route) = Entry(nextId++, route)
}
