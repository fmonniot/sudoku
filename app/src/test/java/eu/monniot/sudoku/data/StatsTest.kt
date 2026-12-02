package eu.monniot.sudoku.data

import eu.monniot.sudoku.engine.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    private val today = LocalDate.of(2026, 12, 1)
    private var id = 0L
    private fun rec(daysAgo: Long, solved: Boolean = true, daily: Boolean = true, ms: Long = 60_000, d: Difficulty = Difficulty.Medium) =
        GameRecord(id++, d, today.minusDays(daysAgo).toString(), ms, 0, 0, solved, daily)

    @Test
    fun `daily streak counts consecutive solved days and survives until today ends`() {
        val stats = Stats(listOf(rec(1), rec(2), rec(3), rec(5), rec(6), rec(7), rec(8), rec(4, solved = false)))
        assertEquals(Streak(current = 3, longest = 4), stats.dailyStreak(today))
        assertEquals(Streak(current = 4, longest = 4), Stats(stats.records + rec(0)).dailyStreak(today))
        assertEquals(0, stats.dailyStreak(today.plusDays(2)).current)
    }

    @Test
    fun `per difficulty stats only use solved games for times`() {
        val stats = Stats(listOf(rec(1, ms = 100_000), rec(2, ms = 50_000), rec(3, solved = false, ms = 1), rec(1, d = Difficulty.Hard)))
        val m = stats.forDifficulty(Difficulty.Medium)
        assertEquals(3, m.played)
        assertEquals(67, m.solvedPercent)
        assertEquals(50_000L, m.bestMs)
        assertEquals(75_000L, m.averageMs)
    }

    @Test
    fun `durations format as m-ss or h-mm-ss`() {
        assertEquals("7:42", formatDuration(462_000))
        assertEquals("1:02:05", formatDuration(3_725_000))
    }
}
