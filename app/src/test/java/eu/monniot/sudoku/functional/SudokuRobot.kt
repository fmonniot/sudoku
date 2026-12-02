package eu.monniot.sudoku.functional

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import eu.monniot.sudoku.SudokuViewModel
import eu.monniot.sudoku.data.SettingsRepository
import eu.monniot.sudoku.data.ThemeMode
import eu.monniot.sudoku.data.Toggle
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.game.Game
import kotlinx.coroutines.runBlocking
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** The Fold 8 windows from the fold8-display skill, as Robolectric qualifiers. */
enum class Screen(val qualifiers: String) {
    Cover("w475dp-h751dp-port-420dpi"),
    CoverLandscape("w751dp-h475dp-land-420dpi"),
    InnerLandscape("w933dp-h704dp-land-420dpi"),
    InnerPortrait("w704dp-h933dp-port-420dpi"),
}

/**
 * Runs before the activity starts: sizes the window for [screen], deletes the saved
 * game and history, and puts every setting back to its default. The settings DataStore is a process-wide singleton
 * that outlives a Robolectric test, so without the reset one test's toggles leak
 * into the next.
 */
class AppSetupRule(private val screen: Screen) : TestRule {
    override fun apply(base: Statement, description: Description) = object : Statement() {
        override fun evaluate() {
            RuntimeEnvironment.setQualifiers(screen.qualifiers)
            val context = ApplicationProvider.getApplicationContext<Context>()
            // Robolectric keeps filesDir between the tests of a class: start with no saved game or history.
            context.filesDir.listFiles { f -> f.name.contains(".json") }?.forEach { it.delete() }
            forgetCachedApplication()
            val repo = SettingsRepository(context)
            runBlocking {
                for (t in Toggle.entries) repo.set(t, t.default)
                repo.setTheme(ThemeMode.System)
            }
            base.evaluate()
        }
    }
}

/**
 * Lifecycle's AndroidViewModelFactory keeps the first Application it sees in a static
 * field. Robolectric creates a new Application per test, so without this every later
 * test's view model would read and write the first test's (deleted) files.
 */
private fun forgetCachedApplication() {
    ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply {
        isAccessible = true
        set(null, null)
    }
}

/**
 * Drives the app the way a player does: through the labels TalkBack reads out
 * (cell descriptions, keypad and tool labels), never by calling the view model.
 * The view model is only read, to learn the puzzle's solution.
 */
class SudokuRobot(
    private val rule: ComposeTestRule,
    private val activity: () -> ComponentActivity,
    val screen: Screen,
) {
    val vm: SudokuViewModel get() = ViewModelProvider(activity())[SudokuViewModel::class.java]
    val game: Game get() = vm.game.value!!

    val emptyCells: List<Int> get() = (0 until 81).filter { game.puzzle.givens[it] == 0 }
    val givenCell: Int get() = (0 until 81).first { game.puzzle.givens[it] != 0 }
    fun solution(i: Int) = game.puzzle.solution[i]
    fun wrong(i: Int) = solution(i) % 9 + 1

    // --- Finders ---

    fun cell(i: Int): SemanticsNodeInteraction =
        rule.onNode(hasContentDescription("Row ${i / 9 + 1}, column ${i % 9 + 1}: ", substring = true))

    fun cellDescription(i: Int): String =
        cell(i).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)!!.single()

    fun key(d: Int): SemanticsNodeInteraction =
        rule.onNode(
            hasContentDescription("Enter $d,", substring = true) or
                hasContentDescription("Toggle note $d,", substring = true),
        )

    /** What a keypad key shows: its digit, then how many are left (or ✓) when that's on. */
    fun keyTexts(d: Int): List<String> =
        key(d).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    fun tool(label: String): SemanticsNodeInteraction = rule.onNode(hasContentDescription(label) and hasClickAction())
    fun hintButton(): SemanticsNodeInteraction = rule.onNode(hasContentDescription("Hint, ", substring = true))
    fun text(t: String, substring: Boolean = false) = rule.onNode(hasText(t, substring = substring))
    fun button(t: String) = rule.onNode(hasText(t) and hasClickAction())

    // --- Home ---

    fun startGame(d: Difficulty) {
        awaitLoaded()
        button(d.name).performScrollTo().performClick()
        waitForGame { it.difficulty == d && it.daily == null && !it.isOver && it.filled == it.puzzle.clueCount }
    }

    fun playDaily() {
        awaitLoaded()
        button("Play").performScrollTo().performClick()
        waitForGame { it.daily != null }
    }

    /** The Continue card: a round play button on the cover (either way up), a "Resume" pill inside. */
    fun resumeFromHome() {
        if (screen == Screen.Cover || screen == Screen.CoverLandscape) rule.onNodeWithDescription("Resume game").performClick()
        else button("Resume").performScrollTo().performClick()
        rule.waitForIdle()
    }

    fun continueCardShown(): Boolean {
        awaitLoaded()
        return rule.onAllNodes(hasText("CONTINUE")).fetchSemanticsNodes().isNotEmpty()
    }

    fun openStatistics() {
        awaitLoaded()
        rule.onNodeWithDescription("Statistics").performClick()
    }

    fun openSettings() {
        awaitLoaded()
        rule.onNodeWithDescription("Settings").performClick()
    }

    // --- Game ---

    fun select(i: Int) {
        cell(i).performClick()
    }

    fun enter(i: Int, d: Int) {
        select(i)
        key(d).performClick()
    }

    fun backToHome() = rule.onNodeWithDescription("Back to home").performClick()

    /** The Solved screen's way home: a "Home" button, or a "Back to home" link in landscape. */
    fun solvedToHome() = rule.onNode((hasText("Home") or hasText("Back to home")) and hasClickAction()).performClick()

    fun solveAll() {
        for (i in emptyCells) if (game.values[i] != solution(i)) enter(i, solution(i))
        rule.waitForIdle()
    }

    fun waitForGame(timeoutMs: Long = 30_000, condition: (Game) -> Boolean) =
        waitUntil(timeoutMs) { vm.game.value?.let(condition) == true }

    /**
     * Waits for work the app finishes off the main thread (puzzle generation, file and
     * DataStore reads). Drains the main looper on each poll: the compose rule only does
     * that itself for an activity it launched.
     */
    fun waitUntil(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        rule.waitUntil(timeoutMs) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
        rule.waitForIdle()
    }

    /** Home renders nothing until the settings, saved game and history are read. */
    fun awaitLoaded() = waitUntil { vm.loaded.value && vm.settings.value != null }

    /** Lets [ms] of wall-clock time pass on the main thread, running the game clock and debounced saves. */
    fun advanceTime(ms: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        rule.waitForIdle()
    }

    private fun ComposeTestRule.onNodeWithDescription(d: String) = onNode(hasContentDescription(d) and hasClickAction())
}

/** Matches nodes whose state description (e.g. a tool's "On") is [state]. */
fun hasStateDescription(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

fun SemanticsNodeInteraction.assertContentDescriptionStartsWith(prefix: String): SemanticsNodeInteraction {
    val actual = fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    if (actual.none { it.startsWith(prefix) }) throw AssertionError("Expected a description starting with '$prefix', got $actual")
    return this
}
