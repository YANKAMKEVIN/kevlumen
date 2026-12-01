package dev.kevin.kevlumen.domain.rules

import dev.kevin.kevlumen.domain.model.Cell
import dev.kevin.kevlumen.domain.model.Hint
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.domain.model.Trace

/**
 * Pourquoi un indice : le cristal de la case [crystal] attend la couleur [want] et reçoit [got]
 * (bits rouge = 1, vert = 2, bleu = 4). [dark] : c'est un cristal d'ombre, qui doit rester dans le noir.
 */
data class HintReason(
    val crystal: Int,
    val want: Int,
    val got: Int,
    val dark: Boolean = false,
) {
    /** Couleurs qui manquent encore au cristal. */
    val missing: Int get() = want and got.inv()

    /** Couleurs reçues en trop. */
    val excess: Int get() = got and want.inv()
}

/**
 * Explique un indice : quel cristal la pièce conseillée sert, et ce qui lui manque. Le cristal choisi
 * est celui que l'indice fait progresser (sa couleur reçue se rapproche de la couleur attendue) ;
 * à défaut, le premier cristal pas encore satisfait.
 */
object HintExplainer {
    fun explain(
        w: Int,
        h: Int,
        grid: List<Cell?>,
        trace: Trace,
        hint: Hint,
    ): HintReason? {
        val after = Optics.trace(w, h, applied(grid, hint))
        var fallback: HintReason? = null
        var best: HintReason? = null
        var bestGain = 0
        for (i in grid.indices) {
            val g = grid[i] ?: continue
            if (g.kind != PieceKind.CRYS && g.kind != PieceKind.DARK) continue
            val want = if (g.kind == PieceKind.CRYS) g.c ?: 0 else 0
            val got = trace.hits[i] ?: 0
            if (got == want) continue
            val reason = HintReason(i, want, got, dark = g.kind == PieceKind.DARK)
            if (fallback == null) fallback = reason
            val gain = distance(want, got) - distance(want, after.hits[i] ?: 0)
            if (gain > bestGain) {
                bestGain = gain
                best = reason
            }
        }
        return best ?: fallback
    }

    /** Plateau une fois l'indice suivi. */
    private fun applied(
        grid: List<Cell?>,
        hint: Hint,
    ): List<Cell?> {
        val next = grid.toMutableList()
        val g = grid.getOrNull(hint.i)
        val kind = hint.kind
        when {
            hint.i !in grid.indices -> Unit
            hint.remove -> next[hint.i] = null
            hint.rot && g != null -> next[hint.i] = g.copy(o = hint.o)
            kind != null -> next[hint.i] = Cell(kind, hint.o, hint.c)
        }
        return next
    }

    /** Nombre de couleurs primaires qui diffèrent entre la couleur attendue et la couleur reçue. */
    private fun distance(
        want: Int,
        got: Int,
    ): Int = (want xor got).countOneBits()
}
