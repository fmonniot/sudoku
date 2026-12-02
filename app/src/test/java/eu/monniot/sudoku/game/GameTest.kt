package eu.monniot.sudoku.game

import eu.monniot.sudoku.data.Settings
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Generator
import eu.monniot.sudoku.engine.Grid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private val puzzle = Generator.generate(Difficulty.Easy, Random(42))
    private val settings = Settings()
    private val empty = (0 until 81).filter { puzzle.givens[it] == 0 }
    private val given = (0 until 81).first { puzzle.givens[it] != 0 }
    private fun game() = Game.new(puzzle, Difficulty.Easy, now = 1)
    private fun wrong(i: Int) = puzzle.solution[i] % 9 + 1

    @Test
    fun `givens cannot be edited`() {
        val g = game().select(given)
        assertSame(g, g.input(1, settings))
        assertSame(g, g.erase())
    }

    @Test
    fun `a correct entry clears that note from its peers`() {
        val cell = empty[0]
        val d = puzzle.solution[cell]
        val peer = Grid.peers[cell].first { puzzle.givens[it] == 0 }
        var g = game().toggleNotesMode().select(peer).input(d, settings).toggleNotesMode()
        assertTrue(g.hasNote(peer, d))
        g = g.select(cell).input(d, settings)
        assertFalse(g.hasNote(peer, d))
        assertEquals(0, g.mistakes)
    }

    @Test
    fun `notes stay when auto-removal is off`() {
        val cell = empty[0]
        val d = puzzle.solution[cell]
        val peer = Grid.peers[cell].first { puzzle.givens[it] == 0 }
        val g = game().toggleNotesMode().select(peer).input(d, settings).toggleNotesMode()
            .select(cell).input(d, settings.copy(autoRemoveNotes = false))
        assertTrue(g.hasNote(peer, d))
    }

    @Test
    fun `three mistakes end the game only while the limit is active`() {
        var g = game()
        for (i in empty.take(3)) g = g.select(i).input(wrong(i), settings)
        assertEquals(3, g.mistakes)
        assertEquals(GameStatus.Lost, g.status)

        var h = game()
        for (i in empty.take(3)) h = h.select(i).input(wrong(i), settings.copy(mistakeLimit = false))
        assertEquals(GameStatus.Playing, h.status)
        // Switching the limit on mid-game: a correct entry doesn't lose, the next mistake does.
        val right = empty[3]
        h = h.select(right).input(puzzle.solution[right], settings)
        assertEquals(GameStatus.Playing, h.status)
        val next = empty[4]
        assertEquals(GameStatus.Lost, h.select(next).input(wrong(next), settings).status)

        var hidden = game()
        for (i in empty.take(3)) hidden = hidden.select(i).input(wrong(i), settings.copy(showMistakes = false))
        assertEquals(0, hidden.mistakes)
        assertEquals(GameStatus.Playing, hidden.status)
    }

    @Test
    fun `undo restores values and notes`() {
        val cell = empty[0]
        val g0 = game().select(cell)
        val g1 = g0.toggleNotesMode().input(3, settings).toggleNotesMode()
        val g2 = g1.input(puzzle.solution[cell], settings)
        assertEquals(g1.values, g2.undo().values)
        assertEquals(g1.notes, g2.undo().notes)
        assertEquals(g0.notes, g2.undo().undo().notes)
        assertFalse(g2.undo().undo().canUndo)
    }

    @Test
    fun `hints fill the selected cell, at most three times`() {
        var g = game().select(empty[5]).hint()
        assertEquals(puzzle.solution[empty[5]], g.values[empty[5]])
        assertEquals(2, g.hintsLeft)
        // With a given selected, the hint goes to the first cell that needs one.
        g = g.select(given).hint()
        assertEquals(puzzle.solution[empty[0]], g.values[empty[0]])
        assertEquals(empty[0], g.selected)
        g = g.hint()
        assertEquals(0, g.hintsLeft)
        assertSame(g, g.hint())
    }

    @Test
    fun `filling the last cell solves the game`() {
        var g = game()
        for (i in empty) g = g.select(i).input(puzzle.solution[i], settings)
        assertEquals(GameStatus.Solved, g.status)
        assertTrue(g.isOver)
    }

    @Test
    fun `the clock stops while paused or over`() {
        val g = game().tick(1000)
        assertEquals(1000, g.elapsedMs)
        assertEquals(1000, g.setPaused(true).tick(500).elapsedMs)
    }

    @Test
    fun `digits left only counts correct entries when mistakes are shown`() {
        val cell = empty[0]
        val g = game().select(cell).input(wrong(cell), settings.copy(mistakeLimit = false))
        val d = wrong(cell)
        assertEquals(g.digitsLeft(showMistakes = false)[d] + 1, g.digitsLeft(showMistakes = true)[d])
    }
}
