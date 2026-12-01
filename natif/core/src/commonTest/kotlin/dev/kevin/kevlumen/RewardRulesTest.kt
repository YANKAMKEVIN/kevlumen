package dev.kevin.kevlumen

import dev.kevin.kevlumen.data.repository.ProgressRepositoryImpl
import dev.kevin.kevlumen.domain.levels.Levels
import dev.kevin.kevlumen.domain.model.Progress
import dev.kevin.kevlumen.domain.model.Rewards
import dev.kevin.kevlumen.domain.model.Streak
import dev.kevin.kevlumen.domain.progress.ChestProgress
import dev.kevin.kevlumen.domain.progress.Performance
import dev.kevin.kevlumen.domain.progress.RewardRules
import dev.kevin.kevlumen.domain.usecase.SpendFreeHintUseCase
import dev.kevin.kit.save.MemoryStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RewardRulesTest {
    private val count = Levels.COUNT

    private fun win(
        p: Progress,
        index: Int,
        today: Long = 100,
        hints: Int = 0,
        moves: Int = RewardRules.par(Levels.level(index)),
    ) = RewardRules.applyWin(p, index, Levels.level(index), moves, hints, today, count)

    @Test
    fun chestOpensEveryTenLevels() {
        var p = Progress()
        for (i in 0 until 9) {
            val (next, out) = win(p, i)
            assertFalse(out.chestOpened)
            assertEquals(ChestProgress(i + 1, 10), out.chest)
            assertEquals(9 - i, out.chest?.remaining)
            p = next
        }
        assertEquals(0, p.rewards.freeHints)
        val (after, out) = win(p, 9)
        assertTrue(out.chestOpened)
        assertEquals(RewardRules.CHEST_HINTS, out.hintsGained)
        assertEquals(Rewards(freeHints = 3, chests = 1), after.rewards)
        assertEquals(ChestProgress(0, 10), out.chest)
        // Rejouer un niveau déjà réussi ne remplit pas le coffre.
        val (again, replay) = win(after, 9)
        assertFalse(replay.chestOpened)
        assertFalse(replay.firstTime)
        assertEquals(after.rewards, again.rewards)
    }

    @Test
    fun noChestLeftOnceEverythingIsDone() {
        val done = (0 until count - 1).associateWith { 3 }
        val (p, out) = win(Progress(done = done, rewards = Rewards(chests = 2)), count - 1)
        assertTrue(out.chestOpened)
        assertNull(out.chest)
        assertEquals(count / RewardRules.CHEST_EVERY, p.rewards.chests)
        assertNull(RewardRules.chestProgress(count, count))
        assertNull(RewardRules.chestProgress(30, 35), "plus assez de niveaux pour remplir un coffre")
        assertEquals(ChestProgress(5, 10), RewardRules.chestProgress(25, 30))
    }

    @Test
    fun migratedPlayerGetsOwedChestsAtNextWin() {
        val done = (0 until 20).associateWith { 2 }
        val (p, out) = win(Progress(done = done), 20)
        assertTrue(out.chestOpened)
        assertEquals(6, out.hintsGained)
        assertEquals(Rewards(freeHints = 6, chests = 2), p.rewards)
    }

    @Test
    fun freeHintsAreCapped() {
        val done = (0 until 9).associateWith { 3 }
        val (p, out) = win(Progress(done = done, rewards = Rewards(freeHints = 8)), 9)
        assertEquals(RewardRules.MAX_FREE_HINTS, p.rewards.freeHints)
        assertEquals(1, out.hintsGained)
    }

    @Test
    fun streakGrowsDayAfterDay() {
        val (d1, o1) = win(Progress(), 0, today = 100)
        assertEquals(Streak(100, 1, 1), d1.streak)
        assertFalse(o1.streakExtended)
        assertEquals(0, o1.hintsGained)
        val (same, o1b) = win(d1, 1, today = 100)
        assertEquals(Streak(100, 1, 1), same.streak)
        assertFalse(o1b.streakExtended)
        val (d2, o2) = win(same, 2, today = 101)
        assertEquals(Streak(101, 2, 2), d2.streak)
        assertTrue(o2.streakExtended)
        assertEquals(2, o2.streak)
        assertEquals(RewardRules.STREAK_HINTS, o2.hintsGained)
        // Un jour manqué : la série repart, la meilleure reste.
        val (d4, o4) = win(d2, 3, today = 103)
        assertEquals(Streak(103, 1, 2), d4.streak)
        assertFalse(o4.streakExtended)
        // Horloge reculée : pas de série négative ni de cadeau.
        val (back, ob) = win(d4, 4, today = 50)
        assertEquals(Streak(50, 1, 2), back.streak)
        assertFalse(ob.streakExtended)
    }

    @Test
    fun currentStreakExpires() {
        val s = Streak(100, 4, 6)
        assertEquals(4, RewardRules.currentStreak(s, 100))
        assertEquals(4, RewardRules.currentStreak(s, 101))
        assertEquals(0, RewardRules.currentStreak(s, 102))
        assertEquals(0, RewardRules.currentStreak(Streak(), 100))
        assertTrue(RewardRules.playedToday(s, 100))
        assertFalse(RewardRules.playedToday(s, 101))
    }

    @Test
    fun performanceNamesTheWin() {
        val level = Levels.level(1)
        // Niveau 2 : deux miroirs fixes à tourner d'un cran chacun.
        assertEquals(2, RewardRules.par(level))
        assertEquals(1, RewardRules.par(Levels.level(0)))
        assertEquals(Performance.PERFECT, RewardRules.performance(level, 2, 0))
        assertEquals(Performance.UNAIDED, RewardRules.performance(level, 5, 0))
        assertEquals(Performance.ONE_HINT, RewardRules.performance(level, 2, 1))
        assertEquals(Performance.HELPED, RewardRules.performance(level, 2, 3))
        assertEquals(Performance.PERFECT, win(Progress(), 1).second.performance)
        assertEquals(2, win(Progress(), 1, hints = 1).second.stars)
    }

    @Test
    fun everyLevelHasAPar() {
        for (i in 0 until count) assertTrue(RewardRules.par(Levels.level(i)) > 0, "niveau ${i + 1}")
    }

    @Test
    fun freeHintIsSpentOnce() {
        val repo = ProgressRepositoryImpl(MemoryStore())
        val spend = SpendFreeHintUseCase(repo)
        assertFalse(spend())
        repo.update { it.copy(rewards = Rewards(freeHints = 1, chests = 1)) }
        assertTrue(spend())
        assertEquals(Rewards(freeHints = 0, chests = 1), repo.progress.value.rewards)
        assertFalse(spend())
    }
}
