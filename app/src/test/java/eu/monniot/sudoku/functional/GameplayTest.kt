package eu.monniot.sudoku.functional

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import eu.monniot.sudoku.MainActivity
import eu.monniot.sudoku.data.formatDuration
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Grid
import eu.monniot.sudoku.game.GameStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/** Playing a game through the board, keypad and tools, on each Fold 8 window. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class GameplayTest(private val screen: Screen) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun screens() = Screen.entries.map { arrayOf(it) }
    }

    @get:Rule(order = 0)
    val setup = AppSetupRule(screen)

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private val app = SudokuRobot(rule, { rule.activity }, screen)

    @Before
    fun startEasyGame() {
        app.startGame(Difficulty.Easy)
    }

    @Test
    fun `a new game shows the header, an untouched board and the keypad`() {
        app.text("Easy").assertIsDisplayed()
        app.text("Mistakes 0 of 3").assertIsDisplayed()
        for (i in 0 until 81) {
            val expected = app.game.puzzle.givens[i].let { if (it == 0) "empty" else "$it, given" }
            assertTrue(app.cellDescription(i), app.cellDescription(i).endsWith(": $expected"))
        }
        val left = app.game.digitsLeft(showMistakes = true)
        for (d in 1..9) {
            app.key(d).assertIsDisplayed()
            assertEquals(listOf("$d", if (left[d] == 0) "✓" else "${left[d]}"), app.keyTexts(d))
        }
        for (tool in listOf("Undo", "Erase", "Notes")) app.tool(tool).assertIsDisplayed()
        app.hintButton().assertIsDisplayed()
    }

    @Test
    fun `entering the right digit fills the cell without a mistake`() {
        val cell = app.emptyCells[0]
        val d = app.solution(cell)
        val leftBefore = app.game.digitsLeft(showMistakes = true)[d]
        app.enter(cell, d)
        assertTrue(app.cellDescription(cell).endsWith(": $d"))
        app.text("Mistakes 0 of 3").assertIsDisplayed()
        app.key(d).assertContentDescriptionStartsWith("Enter $d, ${leftBefore - 1} left")
    }

    @Test
    fun `a wrong digit is marked and counted as a mistake`() {
        val cell = app.emptyCells[0]
        app.enter(cell, app.wrong(cell))
        assertTrue(app.cellDescription(cell).endsWith(": ${app.wrong(cell)}, mistake"))
        app.text("Mistakes 1 of 3").assertIsDisplayed()
    }

    @Test
    fun `givens cannot be overwritten or erased`() {
        val cell = app.givenCell
        val before = app.cellDescription(cell)
        app.select(cell)
        app.key(app.solution(cell) % 9 + 1).performClick()
        app.tool("Erase").performClick()
        assertEquals(before, app.cellDescription(cell))
        app.text("Mistakes 0 of 3").assertIsDisplayed()
    }

    @Test
    fun `notes mode toggles pencil marks and a correct entry clears them from peers`() {
        val a = app.emptyCells.first { i -> Grid.peers[i].any { app.game.puzzle.givens[it] == 0 } }
        val b = Grid.peers[a].first { app.game.puzzle.givens[it] == 0 }
        val d = app.solution(b)
        val other = (1..9).first { it != d }

        app.tool("Notes").performClick()
        rule.onNode(hasStateDescription("On") and hasText("Notes on")).assertIsDisplayed()
        app.key(d).assertContentDescriptionStartsWith("Toggle note $d,")
        app.enter(a, d)
        app.key(other).performClick()
        assertTrue(app.cellDescription(a), app.cellDescription(a).endsWith(": notes ${listOf(d, other).sorted().joinToString(" ")}"))
        // Tapping a note again removes it.
        app.key(other).performClick()
        assertTrue(app.cellDescription(a).endsWith(": notes $d"))

        app.tool("Notes").performClick()
        app.text("Notes off").assertIsDisplayed()
        app.enter(b, d)
        assertTrue(app.cellDescription(a), app.cellDescription(a).endsWith(": empty"))
    }

    @Test
    fun `erase clears an entry but not the mistake, undo steps back through moves`() {
        val (x, y) = app.emptyCells
        app.enter(x, app.wrong(x))
        app.tool("Erase").performClick()
        assertTrue(app.cellDescription(x).endsWith(": empty"))
        app.text("Mistakes 1 of 3").assertIsDisplayed()

        app.enter(y, app.solution(y))
        app.tool("Undo").performClick()
        assertTrue(app.cellDescription(y).endsWith(": empty"))
        // Undoing the erase brings the wrong digit back.
        app.tool("Undo").performClick()
        assertTrue(app.cellDescription(x).endsWith(": ${app.wrong(x)}, mistake"))
        app.tool("Undo").performClick()
        assertTrue(app.cellDescription(x).endsWith(": empty"))
        assertFalse(app.game.canUndo)
    }

    @Test
    fun `hints fill the selected cell, three per game`() {
        val cells = app.emptyCells.take(4)
        for ((n, cell) in cells.take(3).withIndex()) {
            rule.onNode(hasContentDescription("Hint, ${3 - n} left")).assertIsDisplayed()
            app.select(cell)
            app.hintButton().performClick()
            assertTrue(app.cellDescription(cell).endsWith(": ${app.solution(cell)}"))
        }
        rule.onNode(hasContentDescription("Hint, 0 left")).assertIsDisplayed()
        app.select(cells[3])
        app.hintButton().performClick()
        assertTrue(app.cellDescription(cells[3]).endsWith(": empty"))
    }

    @Test
    fun `a hint with a given selected goes to the first cell that needs one`() {
        app.select(app.givenCell)
        app.hintButton().performClick()
        val first = app.emptyCells[0]
        assertTrue(app.cellDescription(first).endsWith(": ${app.solution(first)}"))
        assertEquals(first, app.game.selected)
    }

    @Test
    fun `pausing hides the board and stops the clock`() {
        app.advanceTime(3_000)
        val before = app.game.elapsedMs
        assertTrue("clock ran: $before", before >= 2_000)
        app.text(formatDuration(before)).assertIsDisplayed()

        rule.onNode(hasContentDescription("Pause")).performClick()
        app.text("Paused").assertIsDisplayed()
        app.cell(0).assertDoesNotExist()
        val paused = app.game.elapsedMs
        app.advanceTime(5_000)
        assertEquals(paused, app.game.elapsedMs)

        app.button("Resume").performClick()
        app.cell(0).assertIsDisplayed()
        app.advanceTime(2_000)
        assertTrue(app.game.elapsedMs > paused)
    }

    @Test
    fun `the third mistake ends the game and records a loss`() {
        val cells = app.emptyCells.take(3)
        for (i in cells) app.enter(i, app.wrong(i))
        app.text("Out of mistakes").assertIsDisplayed()
        app.cell(0).assertDoesNotExist()
        assertEquals(GameStatus.Lost, app.game.status)
        assertEquals(listOf(false), app.vm.stats.value.records.map { it.solved })

        app.button("Home").performClick()
        rule.waitForIdle()
        assertFalse("a lost game cannot be continued", app.continueCardShown())
    }

    @Test
    fun `the lost card starts a fresh game of the same difficulty`() {
        val lostId = app.game.id
        for (i in app.emptyCells.take(3)) app.enter(i, app.wrong(i))
        app.button("New Easy game").performClick()
        app.waitForGame { it.id != lostId }
        app.text("Mistakes 0 of 3").assertIsDisplayed()
        assertEquals(Difficulty.Easy, app.game.difficulty)
    }

    @Test
    fun `filling the board shows the Solved screen and records the win`() {
        app.enter(app.emptyCells[0], app.wrong(app.emptyCells[0]))
        app.solveAll()
        app.text("Solved").assertIsDisplayed()
        rule.onNode(hasText("Mistakes") and hasText("1")).assertIsDisplayed()
        rule.onNode(hasText("Hints") and hasText("0")).assertIsDisplayed()
        // Landscape windows get the two-pane Solved screen, which compares to your personal best.
        if (screen == Screen.InnerLandscape || screen == Screen.CoverLandscape) rule.onNode(hasText("Personal best")).assertExists()
        else app.text("First Easy game solved").assertExists()
        val records = app.vm.stats.value.records
        assertEquals(1, records.size)
        assertTrue(records.single().solved)
        assertEquals(1, records.single().mistakes)

        app.solvedToHome()
        rule.waitForIdle()
        assertFalse(app.continueCardShown())
        rule.onNode(hasText("Easy") and hasText("Best ", substring = true)).assertExists()
    }

    @Test
    fun `the Solved screen offers the next difficulty`() {
        app.solveAll()
        // Regression: the new game used to open and immediately bounce back to Home.
        app.button("Try Medium").performClick()
        app.waitForGame { it.difficulty == Difficulty.Medium }
        app.text("Medium").assertIsDisplayed()
        app.text("Mistakes 0 of 3").assertIsDisplayed()
    }
}
