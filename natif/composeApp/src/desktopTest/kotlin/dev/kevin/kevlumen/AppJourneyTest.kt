package dev.kevin.kevlumen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevlumen.di.appModules
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.model.pieceKey
import dev.kevin.kevlumen.domain.repository.ProgressRepository
import dev.kevin.kevlumen.domain.rules.Puzzle
import dev.kevin.kevlumen.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, mode rapide) : les 30 niveaux joués au doigt depuis l'écran
 * titre (choisir une pièce de la réserve, toucher une case, faire tourner), d'écran de victoire en écran
 * de victoire ; puis les menus, l'indice, la partie gardée et reprise.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val progress: Progress get() =
        GlobalContext
            .get()
            .get<ProgressRepository>()
            .progress.value

    private fun ComposeUiTest.count(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun ComposeUiTest.exists(tag: String) = count(tag) > 0

    /** Attend qu'un seul écran porte ce nom (les transitions sont finies). */
    private fun ComposeUiTest.waitTag(tag: String) {
        waitForIdle()
        waitUntil(timeoutMillis = TIMEOUT) { count(tag) == 1 }
    }

    private fun ComposeUiTest.tap(tag: String) {
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    /**
     * Résout le niveau affiché comme le ferait un joueur qui suit la solution. Un double du moteur, mené
     * par les mêmes gestes, dit combien de fois toucher une pièce pour l'orienter (un prisme posé se
     * tourne de lui-même vers le rayon).
     */
    @Suppress("CyclomaticComplexMethod")
    private fun ComposeUiTest.solve(index: Int) {
        val level = Levels.level(index)
        val shadow = Puzzle(level, index)
        var selected = -1
        val won = { exists("victoire") }

        fun tapCell(i: Int) {
            val s = shadow.tray.getOrNull(selected)
            if (s != null && s.n > 0 && shadow.grid[i] == null) {
                val o = if (s.kind == PieceKind.PRI) shadow.incomingDir(i).coerceAtLeast(0) else 0
                shadow.place(TrayPiece(s.kind, s.c), o, i, selected)
                if (shadow.tray[selected].n == 0) selected = -1
            } else {
                shadow.rotateAt(i)
            }
            tap("case-$i")
        }

        fun turnTo(
            i: Int,
            o: Int,
        ) {
            var guard = 0
            while (!won() && (shadow.grid[i]?.o ?: 0) != o && guard++ < MAX_TURNS) tapCell(i)
        }

        for (s in level.sol) {
            if (won()) break
            val kind = s.kind ?: continue
            val i = s.y * level.w + s.x
            if (shadow.grid[i] == null) {
                val slot = shadow.tray.indexOfFirst { it.key == pieceKey(kind, s.c) }
                if (selected != slot) {
                    tap("reserve-$slot")
                    selected = slot
                }
                tapCell(i)
            }
            if (kind != PieceKind.FLT) turnTo(i, s.o)
        }
        for (r in level.solRot) if (!won()) turnTo(r.y * level.w + r.x, r.o)
        waitTag("victoire")
    }

    @Test
    fun `les 30 niveaux joues au doigt, d'ecran de victoire en ecran de victoire`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("ecran-titre")
            onNodeWithTag("jouer").performClick()
            for (level in 0 until Levels.COUNT) {
                waitTag("ecran-partie")
                solve(level)
                assertEquals(3, progress.done[level], "niveau ${level + 1}")
                if (level < Levels.COUNT - 1) {
                    tap("suivant")
                } else {
                    assertFalse(exists("suivant"), "pas de niveau suivant après le dernier")
                }
            }
            assertEquals(Levels.COUNT, progress.done.size)
            assertTrue(progress.parties.isEmpty())
            tap("vers-niveaux")
            waitTag("ecran-niveaux")
            tap("retour")
            waitTag("ecran-titre")
        }

    @Test
    fun `menus, indice et partie gardee puis reprise`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("ecran-titre")

            onNodeWithTag("aide").performClick()
            waitTag("ecran-aide")
            tap("retour")
            waitTag("ecran-titre")

            onNodeWithTag("reglages").performClick()
            waitTag("ecran-reglages")
            tap("interrupteur-vibrations")
            assertFalse(progress.settings.haptics)
            tap("interrupteur-son")
            assertFalse(progress.settings.sound)
            tap("interrupteur-son")
            tap("effacer")
            waitTag("annuler-effacement")
            tap("annuler-effacement")
            waitTag("effacer")
            tap("retour")
            waitTag("ecran-titre")

            onNodeWithTag("niveaux").performClick()
            waitTag("ecran-niveaux")
            tap("niveau-0")
            waitTag("ecran-partie")
            tap("indice")
            assertEquals(1, progress.parties[0]?.hints)
            tap("son")
            assertFalse(progress.settings.sound)
            tap("hud-niveaux")
            waitTag("ecran-niveaux")
            tap("niveau-0")
            waitTag("ecran-partie")
            solve(0)
            assertEquals(2, progress.done[0], "un indice coûte une étoile")
            tap("vers-niveaux")
            waitTag("ecran-niveaux")
        }

    private companion object {
        const val TIMEOUT = 20_000L
        const val MAX_TURNS = 4
        val TEST_TIMEOUT = 10.minutes
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

@Composable
private fun TestHost(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, content = content)
}
