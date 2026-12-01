package dev.kevin.kevlumen.ui

import dev.kevin.kevlumen.domain.rules.HintReason
import dev.kevin.kevlumen.ui.text.HintWords
import kotlin.test.Test
import kotlin.test.assertEquals

/** Les phrases d'un indice expliqué, avec les mots français des ressources. */
class HintWordsTest {
    private val words =
        HintWords(
            colors = listOf("", "rouge", "vert", "jaune", "bleu", "magenta", "cyan", "blanc"),
            parts = listOf("du rouge", "du vert", "du bleu"),
            and = "%1\$s et %2\$s",
            comma = "%1\$s, %2\$s",
            want = "Ce cristal est %1\$s : il lui faut %2\$s.",
            wantOnly = "Ce cristal est %1\$s : il lui faut %2\$s, et rien d’autre.",
            nothing = "Aucune lumière ne l’atteint encore.",
            missing = "Il lui manque %1\$s.",
            excess = "Il reçoit %1\$s en trop.",
            missingExcess = "Il lui manque %1\$s et il reçoit %2\$s en trop.",
            dark = "Ce cristal d’ombre doit rester dans le noir.",
            free = "Indice offert.",
        )

    @Test
    fun `les couleurs composees se disent par leurs composantes`() {
        assertEquals("du rouge", words.partitive(1))
        assertEquals("du rouge et du bleu", words.partitive(5))
        assertEquals("du rouge, du vert et du bleu", words.partitive(7))
        assertEquals("", words.partitive(0))
    }

    @Test
    fun `un cristal magenta a moitie eclaire`() {
        assertEquals(
            "Ce cristal est magenta : il lui faut du rouge et du bleu. Il lui manque du bleu.",
            words.explain(HintReason(3, want = 5, got = 1), free = false),
        )
    }

    @Test
    fun `un cristal eteint ou trop eclaire ou les deux`() {
        assertEquals(
            "Ce cristal est rouge : il lui faut du rouge, et rien d’autre. Aucune lumière ne l’atteint encore.",
            words.explain(HintReason(0, want = 1, got = 0), free = false),
        )
        assertEquals(
            "Ce cristal est rouge : il lui faut du rouge, et rien d’autre. Il reçoit du vert et du bleu en trop.",
            words.explain(HintReason(0, want = 1, got = 7), free = false),
        )
        assertEquals(
            "Ce cristal est jaune : il lui faut du rouge et du vert. Il lui manque du vert et il reçoit du bleu en trop.",
            words.explain(HintReason(0, want = 3, got = 5), free = false),
        )
    }

    @Test
    fun `cristal d'ombre et indice offert`() {
        assertEquals(
            "Ce cristal d’ombre doit rester dans le noir. Indice offert.",
            words.explain(HintReason(0, want = 0, got = 2, dark = true), free = true),
        )
    }
}
