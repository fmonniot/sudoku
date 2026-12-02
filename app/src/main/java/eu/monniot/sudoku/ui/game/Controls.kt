package eu.monniot.sudoku.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.monniot.sudoku.data.Settings
import eu.monniot.sudoku.data.formatDuration
import eu.monniot.sudoku.game.Game
import eu.monniot.sudoku.game.MAX_MISTAKES
import eu.monniot.sudoku.ui.theme.CenteredDigits
import eu.monniot.sudoku.ui.theme.Roboto
import eu.monniot.sudoku.ui.theme.SudokuIcons
import eu.monniot.sudoku.ui.theme.SudokuTheme

private val Tabular = TextStyle(fontFamily = Roboto, fontFeatureSettings = "tnum")

fun gameTitle(game: Game): String =
    if (game.daily != null) "Daily · ${game.difficulty.name}" else game.difficulty.name

fun gameSubtitle(game: Game, settings: Settings): String = when {
    !settings.showMistakes -> "${game.puzzle.clueCount} clues · no mistake tracking"
    settings.mistakeLimitActive -> "Mistakes ${game.mistakes} of $MAX_MISTAKES"
    else -> "${game.mistakes} mistake${if (game.mistakes == 1) "" else "s"}"
}

@Composable
fun PauseButton(paused: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Icon(
            if (paused) SudokuIcons.Play else SudokuIcons.Pause,
            contentDescription = if (paused) "Resume" else "Pause",
            tint = SudokuTheme.colors.text,
        )
    }
}

/** Back, title + mistakes, and (optionally) the timer and pause button. */
@Composable
fun GameHeader(
    game: Game,
    settings: Settings,
    withTimer: Boolean,
    timerSize: TextUnit,
    onBack: () -> Unit,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = SudokuTheme.colors
    Row(
        modifier.fillMaxWidth().height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(SudokuIcons.Back, contentDescription = "Back to home", tint = c.text)
        }
        Column(Modifier.weight(1f)) {
            Text(
                gameTitle(game), fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp,
                color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                gameSubtitle(game, settings), fontFamily = Roboto, fontSize = 13.sp, lineHeight = 18.sp,
                color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (withTimer) {
            if (settings.showTimer) {
                Text(
                    formatDuration(game.elapsedMs),
                    style = Tabular,
                    fontSize = timerSize,
                    color = c.muted,
                    modifier = Modifier.padding(end = 2.dp),
                )
            }
            PauseButton(game.paused, onTogglePause, enabled = !game.isOver)
        }
    }
}

/** Inner landscape: the timer gets its own card above the tools. */
@Composable
fun TimerCard(game: Game, settings: Settings, onTogglePause: () -> Unit, modifier: Modifier = Modifier) {
    val c = SudokuTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SudokuTheme.cardRadius))
            .background(c.container)
            .padding(start = 20.dp, top = 10.dp, end = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(if (settings.showTimer) "Time" else "Timer hidden", fontFamily = Roboto, fontSize = 13.sp, color = c.muted)
            Text(
                if (settings.showTimer) formatDuration(game.elapsedMs) else game.difficulty.name,
                style = Tabular,
                fontSize = 34.sp,
                lineHeight = 39.sp,
                fontWeight = FontWeight.Medium,
                color = c.text,
            )
        }
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(c.primaryContainer)
                .clickable(enabled = !game.isOver, role = Role.Button, onClick = onTogglePause)
                .semantics { contentDescription = if (game.paused) "Resume" else "Pause" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (game.paused) SudokuIcons.Play else SudokuIcons.Pause, contentDescription = null, tint = c.onPrimaryContainer)
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    active: Boolean = false,
    description: String = label,
) {
    val c = SudokuTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(SudokuTheme.keyRadius))
            .background(if (active) c.primaryContainer else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                if (active) stateDescription = "On"
            }
            .alpha(if (dimmed) 0.45f else 1f),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val tint = if (active) c.onPrimaryContainer else c.text
        Icon(icon, contentDescription = null, tint = tint)
        Text(label, fontFamily = Roboto, fontSize = 12.sp, color = tint)
    }
}

/** Undo, Erase, Notes and (when allowed) Hint, as a 2×2 grid or a single row. */
@Composable
fun Tools(
    game: Game,
    settings: Settings,
    actions: GameActions,
    grid: Boolean,
    modifier: Modifier = Modifier,
    rowHeight: Dp = 64.dp,
) {
    val tools: List<@Composable (Modifier) -> Unit> = buildList {
        add { m -> ToolButton(SudokuIcons.Undo, "Undo", actions::undo, m, dimmed = !game.canUndo) }
        add { m -> ToolButton(SudokuIcons.Erase, "Erase", actions::erase, m) }
        add { m ->
            ToolButton(
                SudokuIcons.Notes,
                if (game.notesMode) "Notes on" else "Notes off",
                actions::toggleNotesMode,
                m,
                active = game.notesMode,
                description = "Notes",
            )
        }
        if (settings.hints) add { m ->
            ToolButton(
                SudokuIcons.Hint,
                "Hint · ${game.hintsLeft}",
                actions::hint,
                m,
                dimmed = game.hintsLeft <= 0,
                description = "Hint, ${game.hintsLeft} left",
            )
        }
    }
    if (grid) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (pair in tools.chunked(2)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (tool in pair) tool(Modifier.weight(1f).fillMaxHeight())
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (tools.size <= 2) Spacer(Modifier.weight(1f))
        }
    } else {
        Row(modifier.height(rowHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (tool in tools) tool(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** The 3×3 digit pad. Keys fill the space they get. */
@Composable
fun Keypad(
    game: Game,
    settings: Settings,
    onDigit: (Int) -> Unit,
    gap: Dp,
    digitSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val c = SudokuTheme.colors
    val haptics = LocalHapticFeedback.current
    val left = game.digitsLeft(settings.showMistakes)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        for (r in 0 until 3) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (col in 0 until 3) {
                    val d = r * 3 + col + 1
                    val remaining = left[d].coerceAtLeast(0)
                    val done = remaining == 0
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(SudokuTheme.keyRadius))
                            .background(c.keyBg)
                            .clickable(role = Role.Button) {
                                if (settings.haptics && game.canEditSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                }
                                onDigit(d)
                            }
                            .semantics(mergeDescendants = true) {
                                contentDescription =
                                    (if (game.notesMode) "Toggle note $d" else "Enter $d") + ", $remaining left"
                            }
                            .alpha(if (done) 0.4f else 1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            d.toString(),
                            style = CenteredDigits,
                            fontSize = if (game.notesMode) digitSize * 0.72f else digitSize,
                            color = if (game.notesMode) c.note else c.keyText,
                        )
                        if (settings.showDigitsLeft) {
                            Text(
                                if (done) "✓" else remaining.toString(),
                                style = CenteredDigits,
                                fontSize = 11.sp,
                                color = c.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Shown in place of the board while paused or once the game is lost. */
@Composable
fun BoardCover(
    size: Dp,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    val c = SudokuTheme.colors
    val shape = RoundedCornerShape(SudokuTheme.boardRadius)
    Column(
        modifier
            .size(size)
            .clip(shape)
            .background(c.surface)
            .border(2.dp, c.thickLine, shape)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = c.text)
        Text(message, fontFamily = Roboto, fontSize = 14.sp, color = c.muted, textAlign = TextAlign.Center)
        actions()
    }
}
