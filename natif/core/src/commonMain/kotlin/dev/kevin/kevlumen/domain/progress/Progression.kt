package dev.kevin.kevlumen.domain.progress

import dev.kevin.kevlumen.domain.model.Progress

/** Progression : étoiles, déblocage des niveaux, niveau suivant (portage de src/engine/progress.ts). */
object Progression {
    /** Nombre de niveaux ouverts d'avance au-delà du plus loin réussi. */
    const val UNLOCK_AHEAD = 3

    /** Étoiles : 3 sans indice, 2 avec un, 1 au-delà. */
    fun starsFor(hints: Int): Int =
        when (hints) {
            0 -> 3
            1 -> 2
            else -> 1
        }

    /** Enregistre une victoire (garde le meilleur score) ; renvoie la progression et les étoiles de cette partie. */
    fun recordWin(
        p: Progress,
        level: Int,
        hints: Int,
    ): Pair<Progress, Int> {
        val st = starsFor(hints)
        val best = maxOf(p.done[level] ?: 0, st)
        return p.copy(done = p.done + (level to best)) to st
    }

    /** Premier niveau pas encore réussi (0 si tout est fini). */
    fun nextUnfinished(
        p: Progress,
        count: Int,
    ): Int = (0 until count).firstOrNull { (p.done[it] ?: 0) == 0 } ?: 0

    /** Plus haut niveau jouable (les [UNLOCK_AHEAD] suivants le plus loin réussi sont ouverts). */
    fun maxUnlocked(
        p: Progress,
        count: Int,
    ): Int = minOf(count - 1, (p.done.keys.maxOrNull() ?: -1) + UNLOCK_AHEAD)

    data class Totals(
        val done: Int,
        val stars: Int,
    )

    fun totals(p: Progress): Totals = Totals(p.done.size, p.done.values.sum())
}
