package eu.monniot.sudoku.functional

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import eu.monniot.sudoku.MainActivity
import eu.monniot.sudoku.data.Toggle
import eu.monniot.sudoku.engine.Difficulty
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * What survives the app going to the background or being closed and started again.
 * Closing the activity drops its view model, so the relaunched app reads the game
 * and the history back from disk.
 */
@RunWith(RobolectricTestRunner::class)
class LifecycleTest {
    @get:Rule(order = 0)
    val setup = AppSetupRule(Screen.Cover)

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var activity: ComponentActivity
    private val app = SudokuRobot(rule, { activity }, Screen.Cover)

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity = it }
        app.awaitLoaded()
    }

    /** Lets the debounced save run, then closes the app the way the system would. */
    private fun closeApp() {
        app.advanceTime(1_000)
        app.waitUntil { savedGame.exists() }
        scenario.close()
    }

    private val savedGame get() = File(ApplicationProvider.getApplicationContext<android.content.Context>().filesDir, "current_game.json")

    @After
    fun tearDown() {
        if (::scenario.isInitialized) scenario.close()
    }

    @Test
    fun `going to the background pauses the game`() {
        launch()
        app.startGame(Difficulty.Easy)
        scenario.moveToState(Lifecycle.State.CREATED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        app.text("Paused").assertIsDisplayed()
        app.button("Resume").performClick()
        app.cell(0).assertIsDisplayed()
    }

    @Test
    fun `a game in progress survives closing the app`() {
        launch()
        app.startGame(Difficulty.Easy)
        val id = app.game.id
        val (a, b, c) = app.emptyCells
        app.enter(a, app.solution(a))
        app.enter(b, app.wrong(b))
        app.tool("Notes").performClick()
        app.enter(c, 4)
        app.enter(c, 7)
        app.advanceTime(5_000)
        val elapsed = app.game.elapsedMs
        closeApp()

        launch()
        assertTrue(app.continueCardShown())
        app.resumeFromHome()
        assertEquals(id, app.game.id)
        assertTrue(app.cellDescription(a).endsWith(": ${app.solution(a)}"))
        assertTrue(app.cellDescription(b).endsWith(": ${app.wrong(b)}, mistake"))
        assertTrue(app.cellDescription(c), app.cellDescription(c).endsWith(": notes 4 7"))
        app.text("Mistakes 1 of 3").assertIsDisplayed()
        assertTrue("time kept: ${app.game.elapsedMs} vs $elapsed", app.game.elapsedMs >= elapsed)
        // Undo history is saved too.
        app.tool("Undo").performClick()
        assertTrue(app.cellDescription(c).endsWith(": notes 4"))
    }

    @Test
    fun `finished games and settings survive closing the app`() {
        launch()
        app.startGame(Difficulty.Easy)
        app.solveAll()
        app.solvedToHome()
        app.openSettings()
        rule.onNode(hasText(Toggle.Hints.label) and isToggleable()).performScrollTo().performClick()
        app.waitUntil { app.vm.settings.value?.hints == false }
        app.advanceTime(1_000)
        scenario.close()

        launch()
        assertEquals(1, app.vm.stats.value.records.size)
        rule.onNode(hasText("Easy") and hasText("Best ", substring = true)).assertExists()
        app.startGame(Difficulty.Easy)
        app.hintButton().assertDoesNotExist()
    }

    @Test
    fun `an unreadable history is moved aside, not overwritten`() {
        val dir = ApplicationProvider.getApplicationContext<android.content.Context>().filesDir
        File(dir, "history.json").writeText("not json")
        launch()
        assertEquals(0, app.vm.stats.value.records.size)
        app.startGame(Difficulty.Easy)
        app.solveAll()
        app.advanceTime(1_000)
        app.waitUntil { File(dir, "history.json").exists() }
        val aside = dir.listFiles { f -> f.name.startsWith("history.json.unreadable-") }.orEmpty()
        assertEquals(1, aside.size)
        assertEquals("not json", aside[0].readText())
    }

    @Test
    fun `a solved game is not offered as a game to continue`() {
        launch()
        app.startGame(Difficulty.Easy)
        app.solveAll()
        app.advanceTime(1_000)
        scenario.close()

        launch()
        rule.waitForIdle()
        assertTrue(!app.continueCardShown())
        assertEquals(null, app.vm.game.value)
    }
}
