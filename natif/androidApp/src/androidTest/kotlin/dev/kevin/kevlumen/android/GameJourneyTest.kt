package dev.kevin.kevlumen.android

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.TrayPiece
import dev.kevin.kevlumen.domain.model.pieceKey
import dev.kevin.kevlumen.domain.repository.ProgressRepository
import dev.kevin.kevlumen.domain.rules.Puzzle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import java.io.File

/**
 * Parcours complet sur un vrai Android : titre, aide, tout le premier chapitre joué au doigt (réserve,
 * cases, rotations), une partie quittée par le retour système puis reprise, et les 30 niveaux jusqu'à
 * « Lumière éternelle ». Captures d'écran à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevlumen", 0)
            .edit()
            .clear()
            .commit()
        val intent = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true)
        scenario = ActivityScenario.launch(intent)
    }

    @After
    fun close() = scenario.close()

    private val progress: Progress get() =
        GlobalContext
            .get()
            .get<ProgressRepository>()
            .progress.value

    private fun ComposeTestRule.count(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun ComposeTestRule.exists(tag: String) = count(tag) > 0

    private fun ComposeTestRule.waitTag(tag: String) {
        waitForIdle()
        waitUntil(TIMEOUT) { count(tag) == 1 }
    }

    private fun ComposeTestRule.tap(tag: String) {
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    /** Résout le niveau affiché au doigt ; un double du moteur dit combien de fois toucher pour orienter. */
    @Suppress("CyclomaticComplexMethod")
    private fun solve(
        index: Int,
        shot: String? = null,
    ) {
        val level = Levels.level(index)
        val shadow = Puzzle(level, index)
        var selected = -1
        val won = { rule.exists("victoire") }

        fun tapCell(i: Int) {
            val s = shadow.tray.getOrNull(selected)
            if (s != null && s.n > 0 && shadow.grid[i] == null) {
                val o = if (s.kind == PieceKind.PRI) shadow.incomingDir(i).coerceAtLeast(0) else 0
                shadow.place(TrayPiece(s.kind, s.c), o, i, selected)
                if (shadow.tray[selected].n == 0) selected = -1
            } else {
                shadow.rotateAt(i)
            }
            rule.tap("case-$i")
        }

        fun turnTo(
            i: Int,
            o: Int,
        ) {
            var guard = 0
            while (!won() && (shadow.grid[i]?.o ?: 0) != o && guard++ < MAX_TURNS) tapCell(i)
        }

        level.sol.forEachIndexed { k, s ->
            val kind = s.kind ?: return@forEachIndexed
            if (won()) return@forEachIndexed
            val i = s.y * level.w + s.x
            if (shadow.grid[i] == null) {
                val slot = shadow.tray.indexOfFirst { it.key == pieceKey(kind, s.c) }
                if (selected != slot) {
                    rule.tap("reserve-$slot")
                    selected = slot
                }
                tapCell(i)
            }
            if (kind != PieceKind.FLT) turnTo(i, s.o)
            if (shot != null && k == level.sol.size / 2) capture(shot)
        }
        for (r in level.solRot) if (!won()) turnTo(r.y * level.w + r.x, r.o)
        rule.waitTag("victoire")
    }

    @Test
    fun lesTrenteNiveaux() {
        rule.waitTag("ecran-titre")
        capture("01-titre")
        rule.onNodeWithTag("aide").performClick()
        rule.waitTag("ecran-aide")
        capture("02-aide")
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("ecran-titre")

        // Premier niveau joué, puis le retour système quitte la partie pour la liste des niveaux.
        rule.onNodeWithTag("jouer").performClick()
        rule.waitTag("ecran-partie")
        capture("03-partie")
        rule.tap("indice")
        capture("04-indice")
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("ecran-niveaux")
        capture("05-niveaux")
        assertEquals(1, progress.parties[0]?.hints)
        rule.tap("niveau-0")
        rule.waitTag("ecran-partie")
        solve(0)
        capture("06-victoire")
        assertEquals(2, progress.done[0])
        rule.tap("suivant")

        for (level in 1 until Levels.COUNT) {
            rule.waitTag("ecran-partie")
            solve(level, shot = if (level == PRISM_LEVEL) "07-prismes" else null)
            assertEquals("niveau ${level + 1}", 3, progress.done[level])
            if (level < Levels.COUNT - 1) rule.tap("suivant")
        }
        capture("08-fin")
        assertTrue(!rule.exists("suivant"))
        assertEquals(Levels.COUNT, progress.done.size)
        rule.tap("vers-niveaux")
        rule.waitTag("ecran-niveaux")
        capture("09-tout-reussi")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val MAX_TURNS = 4
        const val PNG_QUALITY = 100
        val PRISM_LEVEL = Levels.ALL.indexOfFirst { l -> l.tray.any { it.kind == PieceKind.PRI } }
    }
}
