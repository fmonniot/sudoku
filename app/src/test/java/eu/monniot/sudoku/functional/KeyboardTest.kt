package eu.monniot.sudoku.functional

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import eu.monniot.sudoku.MainActivity
import eu.monniot.sudoku.engine.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/** Playing with a hardware keyboard (the Fold 8 with a Bluetooth keyboard, or the emulator). */
@OptIn(ExperimentalTestApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
class KeyboardTest(private val screen: Screen) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun screens() = listOf(arrayOf<Any>(Screen.Cover), arrayOf<Any>(Screen.InnerLandscape))
    }

    @get:Rule(order = 0)
    val setup = AppSetupRule(screen)

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private val app = SudokuRobot(rule, { rule.activity }, screen)

    private val digitKeys = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)

    private fun press(vararg keys: Long) = rule.onNode(isFocused()).performKeyInput { keys.forEach { pressKey(Key(it)) } }

    @Before
    fun startGame() {
        app.startGame(Difficulty.Easy)
    }

    @Test
    fun `arrows move the selection from the centre and wrap around`() {
        press(Key.DirectionDown.keyCode)
        assertEquals(40, app.game.selected)
        press(Key.DirectionUp.keyCode)
        assertEquals(31, app.game.selected)
        press(Key.DirectionLeft.keyCode, Key.DirectionLeft.keyCode)
        assertEquals(29, app.game.selected)
        app.select(0)
        press(Key.DirectionLeft.keyCode)
        assertEquals(8, app.game.selected)
        press(Key.DirectionUp.keyCode)
        assertEquals(80, app.game.selected)
        press(Key.DirectionDown.keyCode)
        assertEquals(8, app.game.selected)
    }

    @Test
    fun `digits, backspace, N and ctrl-Z edit the board`() {
        val cell = app.emptyCells[0]
        app.select(cell)
        press(digitKeys[app.solution(cell) - 1].keyCode)
        assertTrue(app.cellDescription(cell).endsWith(": ${app.solution(cell)}"))

        press(Key.Backspace.keyCode)
        assertTrue(app.cellDescription(cell).endsWith(": empty"))

        press(Key.N.keyCode)
        app.text("Notes on").assertIsDisplayed()
        press(Key.NumPad3.keyCode, Key.NumPad5.keyCode)
        assertTrue(app.cellDescription(cell).endsWith(": notes 3 5"))

        rule.onNode(isFocused()).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        assertTrue(app.cellDescription(cell).endsWith(": notes 3"))
    }

    @Test
    fun `space pauses and resumes`() {
        press(Key.Spacebar.keyCode)
        app.text("Paused").assertIsDisplayed()
        press(Key.Spacebar.keyCode)
        app.cell(0).assertIsDisplayed()
    }
}
