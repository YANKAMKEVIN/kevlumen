package dev.kevin.kevlumen.domain.progress

import dev.kevin.kevlumen.domain.model.Level
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.Rewards
import dev.kevin.kevlumen.domain.model.Streak
import dev.kevin.kevlumen.domain.rules.startGrid

/** Où en est le prochain coffre : [filled] niveaux réussis sur [size] ; [remaining] avant qu'il s'ouvre. */
data class ChestProgress(
    val filled: Int,
    val size: Int,
) {
    val remaining: Int get() = size - filled
}

/** Qualité d'une victoire, de la meilleure à la plus aidée (sert à choisir la phrase de l'écran de victoire). */
enum class Performance {
    /** Aucun indice et pas un coup de plus que la solution enregistrée. */
    PERFECT,

    /** Aucun indice. */
    UNAIDED,

    /** Un seul indice compté. */
    ONE_HINT,

    /** Plusieurs indices comptés. */
    HELPED,
}

/** Ce qu'une victoire a rapporté. */
data class WinOutcome(
    val stars: Int,
    val performance: Performance,
    /** Le niveau n'avait jamais été réussi. */
    val firstTime: Boolean,
    /** Un coffre vient de s'ouvrir : [hintsGained] indices offerts en plus. */
    val chestOpened: Boolean,
    val hintsGained: Int,
    /** Prochain coffre, ou nul quand tous les niveaux sont réussis. */
    val chest: ChestProgress?,
    /** Série quotidienne après cette victoire ; [streakExtended] : elle vient de gagner un jour. */
    val streak: Int,
    val streakExtended: Boolean,
)

/**
 * Récompenses et rétention, en Kotlin pur : coffre tous les [CHEST_EVERY] niveaux réussis (il offre
 * [CHEST_HINTS] indices qui ne coûtent pas d'étoile), série quotidienne (un indice offert par jour
 * d'affilée à partir du deuxième), et qualité d'une victoire.
 */
object RewardRules {
    const val CHEST_EVERY = 10
    const val CHEST_HINTS = 3

    /** Indice offert quand la série gagne un jour. */
    const val STREAK_HINTS = 1

    /** Réserve maximale d'indices offerts. */
    const val MAX_FREE_HINTS = 9

    /** Coffres mérités pour [done] niveaux réussis. */
    fun chestsEarned(done: Int): Int = done / CHEST_EVERY

    /** Prochain coffre pour [done] niveaux réussis sur [count], ou nul quand il n'y en a plus à gagner. */
    fun chestProgress(
        done: Int,
        count: Int,
    ): ChestProgress? {
        if (done >= count || chestsEarned(done) >= chestsEarned(count)) return null
        return ChestProgress(done % CHEST_EVERY, CHEST_EVERY)
    }

    /**
     * Série après une victoire le jour [today] : inchangée le même jour, un jour de plus le lendemain,
     * remise à un après un jour manqué (ou une horloge reculée).
     */
    fun streakAfterWin(
        s: Streak,
        today: Long,
    ): Streak {
        val last = s.lastDay
        val count =
            when {
                last == today -> maxOf(1, s.count)
                last != null && last == today - 1 -> s.count + 1
                else -> 1
            }
        return Streak(today, count, maxOf(s.best, count))
    }

    /** Série en cours le jour [today] : zéro si le dernier niveau réussi date d'avant-hier ou plus. */
    fun currentStreak(
        s: Streak,
        today: Long,
    ): Int {
        val last = s.lastDay ?: return 0
        return if (last == today || last == today - 1) s.count else 0
    }

    /** Vrai si un niveau a déjà été réussi le jour [today]. */
    fun playedToday(
        s: Streak,
        today: Long,
    ): Boolean = s.lastDay == today

    /** Nombre de coups de la solution enregistrée (pièces à poser, plus rotations des pièces fixes). */
    fun par(level: Level): Int {
        val start = startGrid(level)
        var n = level.sol.size
        for (s in level.solRot) {
            val g = start[s.y * level.w + s.x] ?: continue
            val k = g.kind.orientations
            n += ((s.o - (g.o ?: 0)) % k + k) % k
        }
        return n
    }

    fun performance(
        level: Level,
        moves: Int,
        hints: Int,
    ): Performance =
        when {
            hints == 0 && moves <= par(level) -> Performance.PERFECT
            hints == 0 -> Performance.UNAIDED
            hints == 1 -> Performance.ONE_HINT
            else -> Performance.HELPED
        }

    /**
     * Enregistre la victoire du niveau [index] : meilleures étoiles, série du jour [today], coffres mérités
     * et indices offerts. [count] : nombre de niveaux du jeu.
     */
    @Suppress("LongParameterList")
    fun applyWin(
        p: Progress,
        index: Int,
        level: Level,
        moves: Int,
        hints: Int,
        today: Long,
        count: Int,
    ): Pair<Progress, WinOutcome> {
        val firstTime = (p.done[index] ?: 0) == 0
        val (recorded, stars) = Progression.recordWin(p, index, hints)
        val streak = streakAfterWin(p.streak, today)
        val extended = streak.count > 1 && p.streak.lastDay != today
        val earned = chestsEarned(recorded.done.size)
        val opened = earned > p.rewards.chests
        val gained = (if (opened) (earned - p.rewards.chests) * CHEST_HINTS else 0) + (if (extended) STREAK_HINTS else 0)
        val rewards =
            Rewards(
                freeHints = minOf(MAX_FREE_HINTS, p.rewards.freeHints + gained),
                chests = maxOf(p.rewards.chests, earned),
            )
        val next = recorded.copy(rewards = rewards, streak = streak)
        val outcome =
            WinOutcome(
                stars = stars,
                performance = performance(level, moves, hints),
                firstTime = firstTime,
                chestOpened = opened,
                hintsGained = rewards.freeHints - p.rewards.freeHints,
                chest = chestProgress(recorded.done.size, count),
                streak = streak.count,
                streakExtended = extended,
            )
        return next to outcome
    }
}
