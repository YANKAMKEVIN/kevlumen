package dev.kevin.kevlumen.presentation.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigatorTest {
    private fun AppNavigator.routes() = entries.value.map { it.route }

    @Test
    fun `le jeu demarre au titre et le retour y laisse le systeme fermer l'appli`() {
        val nav = AppNavigator()
        assertEquals(Route.Title, nav.current)
        assertFalse(nav.canGoBack)
        assertFalse(nav.back())
    }

    @Test
    fun `une partie lancee du titre se joue au-dessus de la liste des niveaux`() {
        val nav = AppNavigator()
        nav.play(3)
        assertEquals(listOf(Route.Title, Route.Levels, Route.Game(3)), nav.routes())
        nav.levels()
        assertEquals(listOf(Route.Title, Route.Levels), nav.routes())
        assertTrue(nav.lastWasPop)
    }

    @Test
    fun `le niveau suivant remplace le precedent`() {
        val nav = AppNavigator()
        nav.open(Route.Levels)
        nav.play(0)
        nav.play(1)
        assertEquals(listOf(Route.Title, Route.Levels, Route.Game(1)), nav.routes())
        val ids = nav.entries.value.map { it.id }
        assertEquals(ids.distinct(), ids)
        assertTrue(nav.back())
        assertEquals(Route.Levels, nav.current)
    }

    @Test
    fun `quitter une partie sans liste en dessous y mene quand meme`() {
        val nav = AppNavigator()
        nav.home(Route.Game(2))
        nav.levels()
        assertEquals(listOf(Route.Title, Route.Levels), nav.routes())
    }

    @Test
    fun `aide et reglages s'ouvrent par-dessus le titre`() {
        val nav = AppNavigator()
        nav.open(Route.Help)
        assertEquals(listOf(Route.Title, Route.Help), nav.routes())
        nav.back()
        nav.open(Route.Settings)
        nav.replace(Route.Help)
        assertEquals(listOf(Route.Title, Route.Help), nav.routes())
        assertFalse(nav.lastWasPop)
    }
}
