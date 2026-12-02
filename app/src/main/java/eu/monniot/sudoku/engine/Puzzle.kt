package eu.monniot.sudoku.engine

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.random.Random

@Serializable
enum class Difficulty(val clues: IntRange) {
    Easy(38..42),
    Medium(30..34),
    Hard(26..29),
    Expert(22..25);

    val next: Difficulty? get() = entries.getOrNull(ordinal + 1)

    companion object {
        /** Difficulty of the daily challenge for [date]: harder towards the weekend. */
        fun forDaily(date: LocalDate): Difficulty = when (date.dayOfWeek) {
            DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY -> Medium
            DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY -> Hard
            DayOfWeek.SATURDAY -> Expert
            DayOfWeek.SUNDAY -> Easy
        }
    }
}

/** A puzzle as 81 cells, row-major. `0` marks an empty cell in [givens]. */
@Serializable
data class Puzzle(val givens: List<Int>, val solution: List<Int>) {
    init {
        require(givens.size == 81 && solution.size == 81)
    }

    val clueCount: Int get() = givens.count { it != 0 }
}

object Grid {
    fun row(i: Int) = i / 9
    fun col(i: Int) = i % 9
    fun box(i: Int) = (i / 27) * 3 + (i % 9) / 3

    /** The 20 cells that share a row, column or box with each cell. */
    val peers: Array<IntArray> = Array(81) { i ->
        (0 until 81).filter { j ->
            j != i && (row(j) == row(i) || col(j) == col(i) || box(j) == box(i))
        }.toIntArray()
    }
}

/** Bitmask backtracking solver (most-constrained cell first). */
object Solver {
    /** Counts solutions of [cells] (0 = empty), stopping once [limit] is reached. */
    fun countSolutions(cells: IntArray, limit: Int = 2): Int {
        val state = State.from(cells) ?: return 0
        return state.count(limit)
    }

    fun solve(cells: IntArray): IntArray? {
        val state = State.from(cells) ?: return null
        return if (state.fill(null)) state.cells else null
    }

    /** A random complete grid. */
    fun randomSolution(random: Random): IntArray {
        val state = State.from(IntArray(81))!!
        check(state.fill(random))
        return state.cells
    }

    private class State(
        val cells: IntArray,
        val rows: IntArray,
        val cols: IntArray,
        val boxes: IntArray,
    ) {
        fun candidates(i: Int): Int =
            ALL and (rows[Grid.row(i)] or cols[Grid.col(i)] or boxes[Grid.box(i)]).inv()

        fun set(i: Int, d: Int) {
            val bit = 1 shl d
            cells[i] = d
            rows[Grid.row(i)] = rows[Grid.row(i)] or bit
            cols[Grid.col(i)] = cols[Grid.col(i)] or bit
            boxes[Grid.box(i)] = boxes[Grid.box(i)] or bit
        }

        fun unset(i: Int, d: Int) {
            val mask = (1 shl d).inv()
            cells[i] = 0
            rows[Grid.row(i)] = rows[Grid.row(i)] and mask
            cols[Grid.col(i)] = cols[Grid.col(i)] and mask
            boxes[Grid.box(i)] = boxes[Grid.box(i)] and mask
        }

        /** Most constrained empty cell, -1 when full, -2 when some cell has no candidate. */
        fun pick(): Int {
            var best = -1
            var bestCount = 10
            for (i in 0 until 81) {
                if (cells[i] != 0) continue
                val n = Integer.bitCount(candidates(i))
                if (n == 0) return -2
                if (n < bestCount) {
                    best = i
                    bestCount = n
                    if (n == 1) break
                }
            }
            return best
        }

        fun count(limit: Int): Int {
            val i = pick()
            if (i == -1) return 1
            if (i == -2) return 0
            var total = 0
            var mask = candidates(i)
            while (mask != 0) {
                val bit = mask and -mask
                mask = mask xor bit
                val d = Integer.numberOfTrailingZeros(bit)
                set(i, d)
                total += count(limit - total)
                unset(i, d)
                if (total >= limit) break
            }
            return total
        }

        fun fill(random: Random?): Boolean {
            val i = pick()
            if (i == -1) return true
            if (i == -2) return false
            val digits = (1..9).filter { candidates(i) and (1 shl it) != 0 }
                .let { if (random != null) it.shuffled(random) else it }
            for (d in digits) {
                set(i, d)
                if (fill(random)) return true
                unset(i, d)
            }
            return false
        }

        companion object {
            const val ALL = 0b11_1111_1110

            fun from(input: IntArray): State? {
                val s = State(IntArray(81), IntArray(9), IntArray(9), IntArray(9))
                for (i in 0 until 81) {
                    val d = input[i]
                    if (d == 0) continue
                    if (s.candidates(i) and (1 shl d) == 0) return null
                    s.set(i, d)
                }
                return s
            }
        }
    }
}

object Generator {
    /**
     * A puzzle with a unique solution and a clue count inside [difficulty]'s range.
     * Removes clues in random order while the solution stays unique; when a grid
     * cannot be thinned enough (common for Expert) it tries another grid and keeps
     * the closest attempt.
     */
    fun generate(difficulty: Difficulty, random: Random = Random.Default): Puzzle {
        val target = difficulty.clues.random(random)
        var best: Puzzle? = null
        repeat(40) {
            val solution = Solver.randomSolution(random)
            val cells = solution.copyOf()
            var clues = 81
            for (i in (0 until 81).shuffled(random)) {
                if (clues <= target) break
                val d = cells[i]
                cells[i] = 0
                if (Solver.countSolutions(cells, 2) == 1) clues-- else cells[i] = d
            }
            val puzzle = Puzzle(cells.toList(), solution.toList())
            if (clues in difficulty.clues) return puzzle
            if (best == null || clues < best!!.clueCount) best = puzzle
        }
        return best!!
    }

    /** The daily challenge for [date]: the same puzzle for everyone on that day. */
    fun daily(date: LocalDate): Puzzle =
        generate(Difficulty.forDaily(date), Random(date.toEpochDay() * 7919 + 17))
}
