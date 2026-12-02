package eu.monniot.sudoku.functional

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.monniot.sudoku.MainActivity
import eu.monniot.sudoku.data.ThemeMode
import eu.monniot.sudoku.data.Toggle
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Grid
import eu.monniot.sudoku.game.GameStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/** Each setting switched in the Settings screen and its effect on a game, on each Fold 8 window. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class SettingsTest(private val screen: Screen) {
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

    private fun switch(t: Toggle) = rule.onNode(hasText(t.label) and isToggleable())

    @Before
    fun openSettings() {
        app.openSettings()
        rule.waitForIdle()
    }

    private fun flip(vararg toggles: Toggle) {
        for (t in toggles) switch(t).performScrollTo().performClick()
        app.waitUntil { toggles.all { t -> t.valueIn(app.vm.settings.value!!) != t.default } }
    }

    private fun playEasy() {
        rule.onNode(hasContentDescription("Back to home") and hasClickAction()).performClick()
        app.startGame(Difficulty.Easy)
    }

    @Test
    fun `every switch starts at its default`() {
        for (t in Toggle.entries) {
            switch(t).performScrollTo()
            if (t.default) switch(t).assertIsOn() else switch(t).assertIsOff()
        }
        app.text(ThemeMode.System.label).assertExists()
    }

    @Test
    fun `hiding mistakes disables the limit and stops marking wrong digits`() {
        flip(Toggle.ShowMistakes)
        switch(Toggle.ShowMistakes).assertIsOff()
        switch(Toggle.MistakeLimit).performScrollTo().assertIsNotEnabled().assertIsOff()

        playEasy()
        app.text("${app.game.puzzle.clueCount} clues · no mistake tracking").assertIsDisplayed()
        val cells = app.emptyCells.take(4)
        for (i in cells) app.enter(i, app.wrong(i))
        for (i in cells) assertTrue(app.cellDescription(i), app.cellDescription(i).endsWith(": ${app.wrong(i)}"))
        assertEquals(GameStatus.Playing, app.game.status)
        assertEquals(0, app.game.mistakes)
    }

    @Test
    fun `without the mistake limit mistakes are counted but never end the game`() {
        switch(Toggle.MistakeLimit).performScrollTo().assertIsEnabled()
        flip(Toggle.MistakeLimit)
        playEasy()
        for (i in app.emptyCells.take(4)) app.enter(i, app.wrong(i))
        app.text("4 mistakes").assertIsDisplayed()
        assertEquals(GameStatus.Playing, app.game.status)
    }

    @Test
    fun `turning hints off removes the hint tool`() {
        flip(Toggle.Hints)
        playEasy()
        app.tool("Undo").assertIsDisplayed()
        app.hintButton().assertDoesNotExist()
    }

    @Test
    fun `turning the timer off hides the time`() {
        flip(Toggle.ShowTimer)
        playEasy()
        app.advanceTime(3_000)
        app.text("0:0", substring = true).assertDoesNotExist()
        if (screen == Screen.InnerLandscape) app.text("Timer hidden").assertIsDisplayed()
        // The pause button stays.
        rule.onNode(hasContentDescription("Pause")).assertIsDisplayed()
    }

    @Test
    fun `hiding digits left drops the counts under the keypad digits`() {
        flip(Toggle.ShowDigitsLeft)
        playEasy()
        for (d in 1..9) assertEquals(listOf("$d"), app.keyTexts(d))
    }

    @Test
    fun `with automatic note removal off, notes survive a correct entry`() {
        flip(Toggle.AutoRemoveNotes)
        playEasy()
        val a = app.emptyCells.first { i -> Grid.peers[i].any { app.game.puzzle.givens[it] == 0 } }
        val b = Grid.peers[a].first { app.game.puzzle.givens[it] == 0 }
        val d = app.solution(b)
        app.tool("Notes").performClick()
        app.enter(a, d)
        app.tool("Notes").performClick()
        app.enter(b, d)
        assertTrue(app.cellDescription(a), app.cellDescription(a).endsWith(": notes $d"))
    }

    @Test
    fun `the theme can be picked from the menu`() {
        rule.onNode(hasText("App theme") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText(ThemeMode.Dark.label) and hasClickAction()).performClick()
        app.waitUntil { app.vm.settings.value?.theme == ThemeMode.Dark }
        rule.onNode(hasText("App theme") and hasClickAction()).performScrollTo()
        app.text(ThemeMode.Dark.label).assertExists()
    }
}
