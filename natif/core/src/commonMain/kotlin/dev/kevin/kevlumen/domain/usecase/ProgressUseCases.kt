package dev.kevin.kevlumen.domain.usecase

import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.Settings
import dev.kevin.kevlumen.domain.progress.RewardRules
import dev.kevin.kevlumen.domain.progress.WinOutcome
import dev.kevin.kevlumen.domain.repository.ProgressRepository
import dev.kevin.kevlumen.domain.rules.Puzzle
import dev.kevin.kevlumen.domain.rules.PuzzleEvent
import kotlinx.coroutines.flow.StateFlow

class ObserveProgressUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): StateFlow<Progress> = repo.progress
}

class UpdateSettingsUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(transform: (Settings) -> Settings): Boolean = repo.update { it.copy(settings = transform(it.settings)) }
}

/** Efface toute la progression (niveaux, parties en cours) ; les réglages sont gardés. */
class ResetProgressUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke() {
        val settings = repo.progress.value.settings
        repo.reset()
        repo.update { it.copy(settings = settings) }
    }
}

/** Charge un niveau et reprend sa partie en cours ; une partie incohérente avec le niveau est oubliée. */
class LoadLevelUseCase(
    private val repo: ProgressRepository,
) {
    data class Loaded(
        val puzzle: Puzzle,
        val resumed: Boolean,
    )

    operator fun invoke(
        index: Int,
        listener: (PuzzleEvent) -> Unit = {},
    ): Loaded {
        val i = index.coerceIn(0, Levels.COUNT - 1)
        val p = Puzzle(Levels.level(i), i, listener)
        val saved = repo.progress.value.parties[i] ?: return Loaded(p, false)
        if (p.restore(saved)) return Loaded(p, true)
        repo.update { it.copy(parties = it.parties - i) }
        return Loaded(p, false)
    }
}

/** Garde la partie en cours du niveau, ou l'efface s'il est comme neuf (comme `savePartie` du jeu web). */
class SavePartieUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(p: Puzzle): Boolean {
        val s = p.toSave()
        val current = repo.progress.value.parties[p.index]
        return when {
            s != null -> if (s == current) true else repo.update { it.copy(parties = it.parties + (p.index to s)) }
            current != null -> repo.update { it.copy(parties = it.parties - p.index) }
            else -> true
        }
    }
}

/**
 * Enregistre la victoire du niveau (meilleures étoiles, série du jour [today], coffre, indices offerts) et
 * oublie sa partie en cours ; renvoie ce que la victoire a rapporté.
 */
class RecordWinUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(
        p: Puzzle,
        today: Long,
    ): WinOutcome {
        var outcome: WinOutcome? = null
        repo.update { cur ->
            val (next, out) = RewardRules.applyWin(cur, p.index, p.level, p.moves, p.hintsUsed, today, Levels.COUNT)
            outcome = out
            next.copy(parties = next.parties - p.index)
        }
        return checkNotNull(outcome)
    }
}

/** Dépense un indice offert (il ne coûte pas d'étoile) ; faux s'il n'y en a plus. */
class SpendFreeHintUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): Boolean {
        var spent = false
        repo.update { cur ->
            spent = cur.rewards.freeHints > 0
            if (spent) cur.copy(rewards = cur.rewards.copy(freeHints = cur.rewards.freeHints - 1)) else cur
        }
        return spent
    }
}
