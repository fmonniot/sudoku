package eu.monniot.sudoku.ui.solved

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.monniot.sudoku.data.GameRecord
import eu.monniot.sudoku.data.Stats
import eu.monniot.sudoku.data.formatDuration
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Generator
import eu.monniot.sudoku.game.Game
import eu.monniot.sudoku.game.GameStatus
import eu.monniot.sudoku.ui.AdaptiveScreen
import eu.monniot.sudoku.ui.Posture
import eu.monniot.sudoku.ui.components.EqualRow
import eu.monniot.sudoku.ui.components.MiniBoard
import eu.monniot.sudoku.ui.components.PillButton
import eu.monniot.sudoku.ui.components.StatTile
import eu.monniot.sudoku.ui.components.numStyle
import eu.monniot.sudoku.ui.theme.Roboto
import eu.monniot.sudoku.ui.theme.SudokuIcons
import eu.monniot.sudoku.ui.theme.SudokuTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

@Composable
fun SolvedScreen(
    game: Game,
    /** The record of [game] in [stats], null only if it was not written yet. */
    record: GameRecord?,
    stats: Stats,
    generating: Difficulty?,
    onNewGame: (Difficulty) -> Unit,
    onHome: () -> Unit,
) {
    val d = game.difficulty
    val date = record?.localDate ?: LocalDate.now()
    val timeMs = record?.timeMs ?: game.elapsedMs
    val subtitle = "${d.name} · ${date.format(longDate)}"
    val tiles = listOf(
        "Time" to formatDuration(timeMs),
        "Mistakes" to (record?.mistakes ?: game.mistakes).toString(),
        "Hints" to (record?.hints ?: game.hintsUsed).toString(),
    )
    val others = stats.records.filter { it.difficulty == d && it.solved && it.id != game.id }
    val avgOthers = if (others.isEmpty()) null else others.sumOf { it.timeMs } / others.size
    val bestOthers = others.minOfOrNull { it.timeMs }

    // Which button started the generation, to show its spinner.
    var pressed by remember { mutableStateOf<Difficulty?>(null) }
    val start: (Difficulty) -> Unit = { pressed = it; onNewGame(it) }
    val loadingNew = generating != null && pressed == d
    val next = d.next
    val loadingNext = generating != null && next != null && pressed == next

    AdaptiveScreen {
        val half = maxWidth / 2
        val fullWidth = maxWidth
        val fullHeight = maxHeight
        val currentPosture = posture
        when (currentPosture) {
            Posture.InnerLandscape -> Row(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .width(half)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    val board = minOf(400.dp, half - 32.dp, fullHeight - 32.dp)
                    SolvedBoard(game, board, SudokuTheme.boardRadius)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 32.dp, top = 24.dp, end = 40.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Badge(56.dp, 28.dp)
                        Column {
                            Text("Solved", fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 34.sp, lineHeight = 40.sp, color = SudokuTheme.colors.text)
                            Text(subtitle, fontFamily = Roboto, fontSize = 15.sp, color = SudokuTheme.colors.muted)
                        }
                    }
                    EqualRow(10.dp, Modifier.fillMaxWidth()) {
                        for ((label, value) in tiles) StatTile(label, value, Modifier.weight(1f), valueSize = 26.sp)
                    }
                    CompareBox(d, timeMs, avgOthers, bestOthers)
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(
                            "New ${d.name} game",
                            { start(d) },
                            Modifier.weight(1f),
                            height = 52.dp,
                            fontSize = 16.sp,
                            loading = loadingNew,
                            enabled = generating == null,
                        )
                        if (next != null) {
                            SecondaryButton("Try ${next.name}", { start(next) }, height = 52.dp, loading = loadingNext, enabled = generating == null)
                        }
                    }
                    Box(
                        Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onHome)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Back to home", fontFamily = Roboto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = SudokuTheme.colors.primary)
                    }
                }
            }
            // The board fills the height on the left; a compact summary and the
            // buttons on the right, with the comparison as one line, as on the cover.
            Posture.CoverLandscape -> Row(Modifier.fillMaxSize()) {
                val board = minOf(fullHeight - 24.dp, fullWidth - 330.dp - 24.dp)
                Box(Modifier.width(board + 24.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    SolvedBoard(game, board, SudokuTheme.boardRadius)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 12.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Badge(44.dp, 24.dp)
                        Column {
                            Text("Solved", fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 34.sp, color = SudokuTheme.colors.text)
                            Text(
                                "${d.name} · ${date.format(shortDate)}", fontFamily = Roboto, fontSize = 14.sp,
                                color = SudokuTheme.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    EqualRow(8.dp, Modifier.fillMaxWidth()) {
                        for ((label, value) in tiles) StatTile(label, value, Modifier.weight(1f), valueSize = 22.sp, centered = true)
                    }
                    Text(
                        compareLine(d, timeMs, avgOthers, bestOthers),
                        style = numStyle(14.sp, color = SudokuTheme.colors.muted),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PillButton(
                        "New ${d.name} game",
                        { start(d) },
                        Modifier.fillMaxWidth().padding(top = 2.dp),
                        loading = loadingNew,
                        enabled = generating == null,
                    )
                    EqualRow(8.dp, Modifier.fillMaxWidth()) {
                        if (next != null) {
                            SecondaryButton("Try ${next.name}", { start(next) }, Modifier.weight(1f), loading = loadingNext, enabled = generating == null)
                        }
                        SecondaryButton("Home", onHome, Modifier.weight(1f))
                    }
                }
            }
            Posture.Cover, Posture.InnerPortrait -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val wide = currentPosture == Posture.InnerPortrait
                Column(
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxHeight()
                        .padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Badge(64.dp, 32.dp)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Solved", fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 40.sp, color = SudokuTheme.colors.text)
                        Text(subtitle, fontFamily = Roboto, fontSize = 15.sp, color = SudokuTheme.colors.muted)
                    }
                    SolvedBoard(game, if (wide) 360.dp else 216.dp, 8.dp, Modifier.padding(top = 4.dp))
                    EqualRow(10.dp, Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        for ((label, value) in tiles) StatTile(label, value, Modifier.weight(1f), centered = true)
                    }
                    Text(
                        compareLine(d, timeMs, avgOthers, bestOthers),
                        style = numStyle(14.sp, color = SudokuTheme.colors.muted),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.weight(1f))
                    PillButton(
                        "New ${d.name} game",
                        { start(d) },
                        Modifier.fillMaxWidth(),
                        height = 52.dp,
                        fontSize = 16.sp,
                        loading = loadingNew,
                        enabled = generating == null,
                    )
                    EqualRow(10.dp, Modifier.fillMaxWidth()) {
                        if (next != null) {
                            SecondaryButton("Try ${next.name}", { start(next) }, Modifier.weight(1f), loading = loadingNext, enabled = generating == null)
                        }
                        SecondaryButton("Home", onHome, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private val longDate = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())
private val shortDate = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

private fun compareLine(d: Difficulty, timeMs: Long, avg: Long?, best: Long?): String = when {
    avg == null -> "First ${d.name} game solved"
    best != null && timeMs < best -> "New personal best"
    timeMs < avg -> "${formatDuration(avg - timeMs)} faster than your ${d.name} average"
    timeMs > avg -> "${formatDuration(timeMs - avg)} slower than your ${d.name} average"
    else -> "Right on your ${d.name} average"
}

@Composable
private fun Badge(size: Dp, iconSize: Dp) {
    val c = SudokuTheme.colors
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(c.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(SudokuIcons.Check, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun SolvedBoard(game: Game, size: Dp, radius: Dp, modifier: Modifier = Modifier) {
    MiniBoard(
        values = game.puzzle.solution,
        givens = game.puzzle.givens,
        size = size,
        radius = radius,
        modifier = modifier,
        fontScale = 0.52f,
    )
}

@Composable
private fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    val c = SudokuTheme.colors
    PillButton(
        text,
        onClick,
        modifier,
        height = height,
        container = c.container,
        content = c.text,
        loading = loading,
        enabled = enabled,
    )
}

@Composable
private fun CompareBox(d: Difficulty, timeMs: Long, avg: Long?, best: Long?) {
    val c = SudokuTheme.colors
    val shape = RoundedCornerShape(SudokuTheme.cardRadius)
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, c.outline, shape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        CompareRow("This game", formatDuration(timeMs), bold = true)
        HorizontalDivider(color = c.outline, thickness = 1.dp)
        CompareRow("Your ${d.name} average", avg?.let(::formatDuration) ?: "—")
        HorizontalDivider(color = c.outline, thickness = 1.dp)
        CompareRow("Personal best", best?.let(::formatDuration) ?: "—")
    }
}

@Composable
private fun CompareRow(label: String, value: String, bold: Boolean = false) {
    val c = SudokuTheme.colors
    val color = if (bold) c.text else c.muted
    val weight = if (bold) FontWeight.SemiBold else FontWeight.Normal
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontFamily = Roboto, fontSize = 15.sp, fontWeight = weight, color = color)
        Text(value, style = numStyle(15.sp, weight, color))
    }
}

// --- Previews ---

private fun previewSolved(): Pair<Game, Stats> {
    val puzzle = Generator.generate(Difficulty.Medium, Random(1))
    val game = Game(
        id = 10,
        difficulty = Difficulty.Medium,
        puzzle = puzzle,
        values = puzzle.solution,
        mistakes = 1,
        hintsUsed = 1,
        elapsedMs = 728_000,
        status = GameStatus.Solved,
    )
    val today = LocalDate.of(2026, 12, 1)
    val stats = Stats(
        listOf(
            GameRecord(1, Difficulty.Medium, today.minusDays(3).toString(), 800_000, 0, 0, true, false),
            GameRecord(2, Difficulty.Medium, today.minusDays(2).toString(), 581_000, 0, 0, true, false),
            GameRecord(3, Difficulty.Medium, today.minusDays(1).toString(), 1_019_000, 2, 1, true, false),
            GameRecord(10, Difficulty.Medium, today.toString(), 728_000, 1, 1, true, false),
        ),
    )
    return game to stats
}

@Preview(name = "Solved cover", widthDp = 475, heightDp = 751)
@Composable
private fun SolvedCoverPreview() {
    val (game, stats) = previewSolved()
    SudokuTheme(darkTheme = false) {
        SolvedScreen(game, stats.records.last(), stats, null, {}, {})
    }
}

@Preview(name = "Solved inner", widthDp = 933, heightDp = 704)
@Composable
private fun SolvedInnerPreview() {
    val (game, stats) = previewSolved()
    SudokuTheme(darkTheme = false) {
        SolvedScreen(game, stats.records.last(), stats, null, {}, {})
    }
}

@Preview(name = "Solved cover landscape", widthDp = 751, heightDp = 475)
@Composable
private fun SolvedCoverLandscapePreview() {
    val (game, stats) = previewSolved()
    SudokuTheme(darkTheme = false) {
        SolvedScreen(game, stats.records.last(), stats, null, {}, {})
    }
}
