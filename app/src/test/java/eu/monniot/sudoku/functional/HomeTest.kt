package eu.monniot.sudoku.functional

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.monniot.sudoku.MainActivity
import eu.monniot.sudoku.engine.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import java.time.LocalDate

/** Home screen, continuing a game, the daily challenge and statistics, on each Fold 8 window. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class HomeTest(private val screen: Screen) {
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

    @Test
    fun `first launch offers the daily challenge and every difficulty`() {
        rule.waitForIdle()
        assertFalse(app.continueCardShown())
        app.text("Daily challenge").assertExists()
        app.button("Play").assertExists()
        for (d in Difficulty.entries) {
            rule.onNode(hasText(d.name) and hasText("No best yet") and hasClickAction()).assertExists()
        }
        rule.onNode(hasContentDescription("Statistics") and hasClickAction()).assertIsDisplayed()
        rule.onNode(hasContentDescription("Settings") and hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun `leaving a game keeps it on a Continue card that resumes it`() {
        app.startGame(Difficulty.Easy)
        val id = app.game.id
        val (a, b) = app.emptyCells
        app.enter(a, app.solution(a))
        app.enter(b, app.wrong(b))

        app.backToHome()
        rule.waitForIdle()
        assertTrue(app.continueCardShown())
        app.text("${app.game.filled} of 81 filled", substring = true).assertExists()
        app.text("1 mistake", substring = true).assertExists()

        app.resumeFromHome()
        assertEquals(id, app.game.id)
        assertTrue(app.cellDescription(a).endsWith(": ${app.solution(a)}"))
        assertTrue(app.cellDescription(b).endsWith(": ${app.wrong(b)}, mistake"))
        app.text("Mistakes 1 of 3").assertIsDisplayed()
    }

    @Test
    fun `starting a new game replaces the one in progress`() {
        app.startGame(Difficulty.Easy)
        val first = app.game.id
        app.backToHome()
        app.startGame(Difficulty.Medium)
        assertNotEquals(first, app.game.id)
        app.text("Medium").assertIsDisplayed()
        app.backToHome()
        rule.waitForIdle()
        rule.onNode(hasText("CONTINUE")).assertExists()
        assertEquals(Difficulty.Medium, app.game.difficulty)
    }

    @Test
    fun `the daily challenge opens today's puzzle and resumes it on a second tap`() {
        val today = LocalDate.now()
        app.playDaily()
        assertEquals(today.toString(), app.game.daily)
        app.text("Daily · ${Difficulty.forDaily(today).name}").assertIsDisplayed()

        val id = app.game.id
        val cell = app.emptyCells[0]
        app.enter(cell, app.solution(cell))
        app.backToHome()
        app.button("Play").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(id, app.game.id)
        assertTrue(app.cellDescription(cell).endsWith(": ${app.solution(cell)}"))
    }

    @Test
    fun `solving the daily challenge marks it solved and starts a streak`() {
        app.playDaily()
        app.solveAll()
        app.text("Solved").assertIsDisplayed()
        app.solvedToHome()
        rule.waitForIdle()
        rule.onNode(hasContentDescription("Daily challenge solved")).assertExists()
        app.button("Play").assertDoesNotExist()
        app.text("1-day streak", substring = true).assertExists()
    }

    @Test
    fun `statistics count finished games per difficulty`() {
        // One win and one loss at Easy.
        app.startGame(Difficulty.Easy)
        app.solveAll()
        app.solvedToHome()
        app.startGame(Difficulty.Easy)
        for (i in app.emptyCells.take(3)) app.enter(i, app.wrong(i))
        app.button("Home").performClick()

        app.openStatistics()
        rule.waitForIdle()
        // Opens on Medium, where nothing was played yet.
        rule.onNode(hasText("Games played") and hasText("0")).assertExists()
        app.text("No games yet").assertExists()

        app.button("Easy").performClick()
        rule.onNode(hasText("Games played") and hasText("2")).assertExists()
        rule.onNode(hasText("Solved") and hasText("50%")).assertExists()
        app.text("Recent easy games").assertExists()
        app.text("Out of mistakes").assertExists()
        app.text("No mistakes").assertExists()
        app.text("No daily streak yet").assertExists()

        rule.onNode(hasContentDescription("Back to home") and hasClickAction()).performClick()
        rule.waitForIdle()
        app.text("Daily challenge").assertExists()
    }
}
