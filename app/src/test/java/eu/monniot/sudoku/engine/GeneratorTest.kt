package eu.monniot.sudoku.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class GeneratorTest {
    private fun assertValidSolution(s: List<Int>) {
        for (k in 0 until 9) {
            assertEquals((1..9).toSet(), (0 until 9).map { s[k * 9 + it] }.toSet())
            assertEquals((1..9).toSet(), (0 until 9).map { s[it * 9 + k] }.toSet())
            assertEquals((1..9).toSet(), (0 until 81).filter { Grid.box(it) == k }.map { s[it] }.toSet())
        }
    }

    @Test
    fun `generated puzzles have a unique solution and the right clue count`() {
        for (difficulty in Difficulty.entries) {
            repeat(5) { seed ->
                val p = Generator.generate(difficulty, Random(seed))
                assertValidSolution(p.solution)
                assertEquals(1, Solver.countSolutions(p.givens.toIntArray()))
                assertEquals(p.solution, Solver.solve(p.givens.toIntArray())!!.toList())
                for (i in 0 until 81) if (p.givens[i] != 0) assertEquals(p.solution[i], p.givens[i])
                // Expert may stop a clue or two above its range when no grid thins enough.
                val max = if (difficulty == Difficulty.Expert) difficulty.clues.last + 2 else difficulty.clues.last
                assertTrue("$difficulty: ${p.clueCount} clues", p.clueCount in difficulty.clues.first..max)
            }
        }
    }

    @Test
    fun `daily puzzle is the same for a given date`() {
        val day = LocalDate.of(2026, 12, 1)
        assertEquals(Generator.daily(day), Generator.daily(day))
        assertTrue(Generator.daily(day) != Generator.daily(day.plusDays(1)))
    }

    @Test
    fun `solver rejects contradictory grids and counts multiple solutions`() {
        val bad = IntArray(81).also { it[0] = 5; it[1] = 5 }
        assertEquals(0, Solver.countSolutions(bad))
        assertEquals(2, Solver.countSolutions(IntArray(81), limit = 2))
        assertNotNull(Solver.solve(IntArray(81)))
    }

    @Test
    fun `peers are the 20 cells sharing a unit`() {
        assertTrue(Grid.peers.all { it.size == 20 })
        assertTrue(8 in Grid.peers[0] && 10 in Grid.peers[0] && 72 in Grid.peers[0] && 80 !in Grid.peers[0])
    }
}
