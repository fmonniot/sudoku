package eu.monniot.sudoku.data

import eu.monniot.sudoku.engine.Difficulty
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.YearMonth

/** One finished game (solved or lost). Abandoned games are not recorded. */
@Serializable
data class GameRecord(
    val id: Long,
    val difficulty: Difficulty,
    /** ISO date the game ended; for a daily challenge, the day it belongs to. */
    val date: String,
    val timeMs: Long,
    val mistakes: Int,
    val hints: Int,
    val solved: Boolean,
    val daily: Boolean,
) {
    val localDate: LocalDate get() = LocalDate.parse(date)
}

data class DifficultyStats(
    val played: Int,
    val solved: Int,
    val bestMs: Long?,
    val averageMs: Long?,
    /** Most recent first. */
    val recent: List<GameRecord>,
) {
    val solvedPercent: Int? get() = if (played == 0) null else (solved * 100 + played / 2) / played
}

data class Streak(val current: Int, val longest: Int)

/** Statistics derived from the list of finished games. */
class Stats(val records: List<GameRecord>) {
    fun forDifficulty(d: Difficulty, recentCount: Int = 3): DifficultyStats {
        val games = records.filter { it.difficulty == d }
        val solved = games.filter { it.solved }
        return DifficultyStats(
            played = games.size,
            solved = solved.size,
            bestMs = solved.minOfOrNull { it.timeMs },
            averageMs = if (solved.isEmpty()) null else solved.sumOf { it.timeMs } / solved.size,
            recent = games.sortedByDescending { it.id }.take(recentCount),
        )
    }

    fun bestMs(d: Difficulty): Long? = records.filter { it.difficulty == d && it.solved }.minOfOrNull { it.timeMs }

    /** Consecutive days with a solved daily challenge. The current streak survives until today ends. */
    fun dailyStreak(today: LocalDate): Streak {
        val days = records.filter { it.daily && it.solved }.map { it.localDate }.toSortedSet()
        var longest = 0
        var run = 0
        var prev: LocalDate? = null
        for (day in days) {
            run = if (prev != null && prev.plusDays(1) == day) run + 1 else 1
            longest = maxOf(longest, run)
            prev = day
        }
        var current = 0
        var day = if (today in days) today else today.minusDays(1)
        while (day in days) {
            current++
            day = day.minusDays(1)
        }
        return Streak(current, longest)
    }

    fun dailySolved(date: LocalDate): Boolean =
        records.any { it.daily && it.solved && it.localDate == date }

    fun solvedIn(month: YearMonth): Int =
        records.count { it.solved && YearMonth.from(it.localDate) == month }
}

/** "12:08", or "1:02:45" past an hour. */
fun formatDuration(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
