package eu.monniot.sudoku.ui.game

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import eu.monniot.sudoku.data.Settings
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Generator
import eu.monniot.sudoku.game.Game
import eu.monniot.sudoku.game.GameStatus
import eu.monniot.sudoku.ui.AdaptiveScreen
import eu.monniot.sudoku.ui.Posture
import eu.monniot.sudoku.ui.theme.Roboto
import eu.monniot.sudoku.ui.theme.SudokuTheme
import kotlin.random.Random

interface GameActions {
    fun select(cell: Int)
    fun input(digit: Int)
    fun erase()
    fun undo()
    fun hint()
    fun toggleNotesMode()
    fun setPaused(paused: Boolean)
}

@Composable
fun GameScreen(
    game: Game,
    settings: Settings,
    actions: GameActions,
    generating: Difficulty?,
    onBack: () -> Unit,
    onNewGame: (Difficulty) -> Unit,
) {
    MistakeHaptics(game, settings)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val togglePause = { actions.setPaused(!game.paused) }

    // Board, or the card that replaces it while paused or after the third mistake.
    val boardSlot: @Composable (Dp) -> Unit = { size ->
        when {
            game.status == GameStatus.Lost -> BoardCover(
                size = size,
                title = "Out of mistakes",
                message = "That was mistake ${game.mistakes}. The puzzle is over, but every new one starts fresh.",
            ) {
                Button(
                    onClick = { onNewGame(game.difficulty) },
                    enabled = generating == null,
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SudokuTheme.colors.primary,
                        contentColor = SudokuTheme.colors.onPrimary,
                    ),
                ) {
                    if (generating != null) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = SudokuTheme.colors.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text("New ${game.difficulty.name} game", fontFamily = Roboto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
                FilledTonalButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                    Text("Home", fontFamily = Roboto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }

            game.paused -> BoardCover(
                size = size,
                title = "Paused",
                message = "The board is hidden while the clock is stopped.",
            ) {
                Button(
                    onClick = togglePause,
                    modifier = Modifier.height(48.dp),
                    contentPadding = ButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SudokuTheme.colors.primary,
                        contentColor = SudokuTheme.colors.onPrimary,
                    ),
                ) {
                    Text("Resume", fontFamily = Roboto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }

            else -> Board(game, settings, size, actions::select)
        }
    }

    AdaptiveScreen {
        val root = Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onKeyEvent { e -> e.type == KeyEventType.KeyDown && handleKey(e.key, e.isCtrlPressed, game, actions) }
        when (posture) {
            Posture.Cover -> {
                // Header 52 + gap 6 + controls (190 tall + 8 padding above and below).
                val controls = 206.dp
                val board = min(maxWidth - 28.dp, maxHeight - 52.dp - 6.dp - controls)
                Column(root.padding(horizontal = 14.dp)) {
                    GameHeader(game, settings, withTimer = true, timerSize = 18.sp, onBack = onBack, onTogglePause = togglePause)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.align(Alignment.CenterHorizontally)) { boardSlot(board) }
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.fillMaxWidth().height(190.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Tools(game, settings, actions, grid = true, modifier = Modifier.width(140.dp).fillMaxHeight())
                            Keypad(game, settings, actions::input, gap = 8.dp, digitSize = 28.sp, modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }

            Posture.InnerLandscape if maxHeight < 480.dp -> {
                // A short landscape window, such as the cover screen turned sideways
                // (~700×400 dp): the board takes the full height and the header moves
                // into the controls panel, which keeps at least 280 dp.
                val board = min(maxHeight - 16.dp, maxWidth - 280.dp - 16.dp)
                Row(root) {
                    Box(Modifier.width(board + 16.dp).fillMaxHeight(), contentAlignment = Alignment.Center) { boardSlot(board) }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().padding(start = 4.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GameHeader(game, settings, withTimer = true, timerSize = 18.sp, onBack = onBack, onTogglePause = togglePause)
                        Tools(game, settings, actions, grid = false, rowHeight = 56.dp, modifier = Modifier.fillMaxWidth())
                        Keypad(game, settings, actions::input, gap = 8.dp, digitSize = 28.sp, modifier = Modifier.fillMaxWidth().weight(1f))
                    }
                }
            }

            Posture.InnerLandscape -> {
                // The board takes the full height (less the header); the controls panel
                // keeps what's left, but never less than 320 dp.
                val board = min(maxHeight - 52.dp - 8.dp - 16.dp, maxWidth - 320.dp - 16.dp)
                // Timer card 76 + tools 64 + 2 gaps of 16, the rest for 3 rows of keys.
                val keysHeight = min(92.dp * 3 + 10.dp * 2, maxHeight - 40.dp - 76.dp - 64.dp - 32.dp)
                Row(root) {
                    Column(
                        Modifier.width(board + 16.dp).fillMaxHeight().padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GameHeader(
                            game, settings, withTimer = false, timerSize = 18.sp, onBack = onBack, onTogglePause = togglePause,
                            modifier = Modifier.width(board),
                        )
                        boardSlot(board)
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().padding(start = 16.dp, top = 20.dp, end = 24.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    ) {
                        TimerCard(game, settings, togglePause)
                        Tools(game, settings, actions, grid = false, rowHeight = 64.dp, modifier = Modifier.fillMaxWidth())
                        Keypad(game, settings, actions::input, gap = 10.dp, digitSize = 36.sp, modifier = Modifier.fillMaxWidth().height(keysHeight))
                    }
                }
            }

            Posture.InnerPortrait -> {
                // The controls below keep a fixed height; the board above gets the rest.
                // Padding 4 + header 52 + gap 8 + keys (3 × 68 + 2 × 10) + padding 8.
                val keysHeight = 68.dp * 3 + 10.dp * 2
                val controls = 4.dp + 52.dp + 8.dp + keysHeight + 8.dp
                val board = min(maxWidth - 32.dp, maxHeight - controls - 8.dp)
                Column(root) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { boardSlot(board) }
                    Column(
                        Modifier.fillMaxWidth().padding(start = 24.dp, top = 4.dp, end = 24.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GameHeader(game, settings, withTimer = true, timerSize = 20.sp, onBack = onBack, onTogglePause = togglePause)
                        Row(
                            Modifier.fillMaxWidth().height(keysHeight),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Tools(game, settings, actions, grid = true, modifier = Modifier.width(180.dp).fillMaxHeight())
                            Keypad(game, settings, actions::input, gap = 10.dp, digitSize = 32.sp, modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

/** A short buzz on each new mistake, when haptics are on. */
@Composable
private fun MistakeHaptics(game: Game, settings: Settings) {
    val haptics = LocalHapticFeedback.current
    var seen by remember(game.id) { mutableIntStateOf(game.mistakes) }
    LaunchedEffect(game.mistakes) {
        if (game.mistakes > seen && settings.haptics) haptics.performHapticFeedback(HapticFeedbackType.Reject)
        seen = game.mistakes
    }
}

/** Hardware keyboard: digits, arrows, Backspace/Delete, N for notes, Ctrl+Z, Space to pause. */
private fun handleKey(key: Key, ctrl: Boolean, game: Game, actions: GameActions): Boolean {
    val digit = when (key) {
        Key.One, Key.NumPad1 -> 1
        Key.Two, Key.NumPad2 -> 2
        Key.Three, Key.NumPad3 -> 3
        Key.Four, Key.NumPad4 -> 4
        Key.Five, Key.NumPad5 -> 5
        Key.Six, Key.NumPad6 -> 6
        Key.Seven, Key.NumPad7 -> 7
        Key.Eight, Key.NumPad8 -> 8
        Key.Nine, Key.NumPad9 -> 9
        else -> 0
    }
    if (digit != 0) {
        actions.input(digit)
        return true
    }
    val sel = game.selected
    fun move(dr: Int, dc: Int) {
        // With nothing selected, the first arrow press selects the centre cell.
        if (sel == null) return actions.select(40)
        val r = (sel / 9 + dr + 9) % 9
        val c = (sel % 9 + dc + 9) % 9
        actions.select(r * 9 + c)
    }
    when {
        key == Key.DirectionUp -> move(-1, 0)
        key == Key.DirectionDown -> move(1, 0)
        key == Key.DirectionLeft -> move(0, -1)
        key == Key.DirectionRight -> move(0, 1)
        key == Key.Backspace || key == Key.Delete -> actions.erase()
        key == Key.N -> actions.toggleNotesMode()
        key == Key.Z && ctrl -> actions.undo()
        key == Key.Spacebar -> actions.setPaused(!game.paused)
        else -> return false
    }
    return true
}

private object PreviewActions : GameActions {
    override fun select(cell: Int) {}
    override fun input(digit: Int) {}
    override fun erase() {}
    override fun undo() {}
    override fun hint() {}
    override fun toggleNotesMode() {}
    override fun setPaused(paused: Boolean) {}
}

private fun previewGame(): Game {
    val puzzle = Generator.generate(Difficulty.Medium, Random(1))
    var g = Game.new(puzzle, Difficulty.Medium, now = 0).copy(elapsedMs = 462_000)
    val empty = (0 until 81).filter { puzzle.givens[it] == 0 }
    for (i in empty.take(10)) g = g.select(i).input(puzzle.solution[i], Settings())
    g = g.select(empty[10]).input(puzzle.solution[empty[10]] % 9 + 1, Settings())
    g = g.toggleNotesMode()
    for (d in listOf(1, 3, 5)) g = g.select(empty[12]).input(d, Settings())
    return g.toggleNotesMode().select(empty[3])
}

@Preview(widthDp = 475, heightDp = 751, name = "Cover")
@Composable
private fun CoverPreview() = SudokuTheme { GameScreen(previewGame(), Settings(), PreviewActions, null, {}, {}) }

@Preview(widthDp = 751, heightDp = 475, name = "Cover landscape")
@Composable
private fun CoverLandscapePreview() = SudokuTheme { GameScreen(previewGame(), Settings(), PreviewActions, null, {}, {}) }

@Preview(widthDp = 933, heightDp = 704, name = "Inner landscape")
@Composable
private fun InnerLandscapePreview() = SudokuTheme { GameScreen(previewGame(), Settings(), PreviewActions, null, {}, {}) }

@Preview(widthDp = 704, heightDp = 933, name = "Inner portrait")
@Composable
private fun InnerPortraitPreview() = SudokuTheme { GameScreen(previewGame(), Settings(), PreviewActions, null, {}, {}) }
