package dev.kevin.kevlumen.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevlumen.domain.rules.HintReason
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.color_masc
import dev.kevin.kevlumen.resources.color_part
import dev.kevin.kevlumen.resources.hint_dark
import dev.kevin.kevlumen.resources.hint_excess
import dev.kevin.kevlumen.resources.hint_free
import dev.kevin.kevlumen.resources.hint_missing
import dev.kevin.kevlumen.resources.hint_missing_excess
import dev.kevin.kevlumen.resources.hint_nothing
import dev.kevin.kevlumen.resources.hint_want
import dev.kevin.kevlumen.resources.hint_want_only
import dev.kevin.kevlumen.resources.list_and
import dev.kevin.kevlumen.resources.list_comma
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Mots d'un indice expliqué, lus une fois dans les ressources puis assemblés sans Compose. */
data class HintWords(
    val colors: List<String>,
    val parts: List<String>,
    val and: String,
    val comma: String,
    val want: String,
    val wantOnly: String,
    val nothing: String,
    val missing: String,
    val excess: String,
    val missingExcess: String,
    val dark: String,
    val free: String,
) {
    /** « du rouge », « du rouge et du bleu », « du rouge, du vert et du bleu ». */
    fun partitive(c: Int): String {
        val names = PRIMARIES.indices.filter { c and PRIMARIES[it] != 0 }.map { parts.getOrElse(it) { "" } }
        if (names.isEmpty()) return ""
        var text = names.first()
        for (k in 1 until names.size) text = (if (k == names.lastIndex) and else comma).fill(text, names[k])
        return text
    }

    /**
     * Phrase d'un indice : la couleur du cristal et ses composantes, puis ce qui lui manque ou ce qu'il
     * reçoit en trop. [free] : l'indice était offert.
     */
    fun explain(
        r: HintReason,
        free: Boolean,
    ): String {
        val first =
            if (r.dark) {
                dark
            } else {
                val name = colors.getOrElse(r.want.coerceIn(0, WHITE)) { "" }
                val single = r.want.countOneBits() == 1
                val head = (if (single) wantOnly else want).fill(name, partitive(r.want))
                val second =
                    when {
                        r.got == 0 -> nothing
                        r.missing != 0 && r.excess != 0 -> missingExcess.fill(partitive(r.missing), partitive(r.excess))
                        r.missing != 0 -> missing.fill(partitive(r.missing))
                        else -> excess.fill(partitive(r.excess))
                    }
                "$head $second"
            }
        return if (free) first + " " + this.free else first
    }

    private companion object {
        const val WHITE = 7
        val PRIMARIES = intArrayOf(1, 2, 4)
    }
}

@Composable
fun hintWords(): HintWords =
    HintWords(
        colors = stringArrayResource(Res.array.color_masc),
        parts = stringArrayResource(Res.array.color_part),
        and = stringResource(Res.string.list_and),
        comma = stringResource(Res.string.list_comma),
        want = stringResource(Res.string.hint_want),
        wantOnly = stringResource(Res.string.hint_want_only),
        nothing = stringResource(Res.string.hint_nothing),
        missing = stringResource(Res.string.hint_missing),
        excess = stringResource(Res.string.hint_excess),
        missingExcess = stringResource(Res.string.hint_missing_excess),
        dark = stringResource(Res.string.hint_dark),
        free = stringResource(Res.string.hint_free),
    )
