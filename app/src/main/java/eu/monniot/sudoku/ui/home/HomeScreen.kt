package eu.monniot.sudoku.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import eu.monniot.sudoku.data.GameRecord
import eu.monniot.sudoku.data.Stats
import eu.monniot.sudoku.data.formatDuration
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Generator
import eu.monniot.sudoku.game.Game
import eu.monniot.sudoku.ui.AdaptiveScreen
import eu.monniot.sudoku.ui.Posture
import eu.monniot.sudoku.ui.components.EqualRow
import eu.monniot.sudoku.ui.components.MiniBoard
import eu.monniot.sudoku.ui.components.PillButton
import eu.monniot.sudoku.ui.components.ProgressTrack
import eu.monniot.sudoku.ui.components.RoundIconButton
import eu.monniot.sudoku.ui.components.StatTile
import eu.monniot.sudoku.ui.components.numStyle
import eu.monniot.sudoku.ui.theme.Roboto
import eu.monniot.sudoku.ui.theme.SudokuIcons
import eu.monniot.sudoku.ui.theme.SudokuTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

@Composable
fun HomeScreen(
    /** The game in progress, if any (never a finished one). */
    game: Game?,
    stats: Stats,
    today: LocalDate,
    /** Difficulty of a puzzle being generated after a tap; show progress on that button. */
    generating: Difficulty?,
    /** Whether [generating] is today's daily challenge rather than a new game. */
    dailyGenerating: Boolean,
    onContinue: () -> Unit,
    onNewGame: (Difficulty) -> Unit,
    onDaily: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
) {
    // The daily card shows its own progress; the new-game buttons only show theirs.
    val busy = generating != null
    val generating = generating.takeUnless { dailyGenerating }
    val daily = DailyInfo(
        date = today,
        difficulty = Difficulty.forDaily(today),
        streak = stats.dailyStreak(today).current,
        solved = stats.dailySolved(today),
    )
    AdaptiveScreen {
        val half = maxWidth / 2
        val fullHeight = maxHeight
        val currentPosture = posture
        when (currentPosture) {
            Posture.Cover -> CoverHome(game, stats, daily, generating, dailyGenerating, busy, onContinue, onNewGame, onDaily, onStats, onSettings)
            // The cover's cards and list, in two scrolling columns under one title row.
            Posture.CoverLandscape -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Title(28, Modifier.weight(1f))
                    HeaderIcons(onStats, onSettings)
                }
                // The "New game" label sits on its own row so both columns' cards start level.
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Spacer(Modifier.weight(1f))
                    SectionLabel("New game", Modifier.weight(1f))
                }
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (game != null) CoverContinueCard(game, onContinue)
                        DailyCard(daily, dailyGenerating, busy, onDaily)
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 12.dp),
                    ) {
                        NewGameList(stats, generating, onNewGame)
                    }
                }
            }
            Posture.InnerLandscape -> Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .width(half)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 32.dp, top = 12.dp, end = 28.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Title(32)
                    }
                    if (game != null) InnerContinueCard(game, onContinue)
                    DailyCard(daily, dailyGenerating, busy, onDaily)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 28.dp, top = 12.dp, end = 32.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderIcons(onStats, onSettings)
                    }
                    SectionLabel("New game")
                    for (pair in Difficulty.entries.chunked(2)) {
                        EqualRow(12.dp, Modifier.fillMaxWidth()) {
                            for (d in pair) {
                                DifficultyTile(d, stats, generating, { onNewGame(d) }, Modifier.weight(1f))
                            }
                        }
                    }
                    SectionLabel("This month", Modifier.padding(top = 8.dp))
                    MonthRow(game, stats, daily)
                }
            }
            Posture.InnerPortrait -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Title(32, Modifier.weight(1f))
                        HeaderIcons(onStats, onSettings)
                    }
                    if (game != null) InnerContinueCard(game, onContinue)
                    DailyCard(daily, dailyGenerating, busy, onDaily)
                    SectionLabel("New game", Modifier.padding(top = 6.dp))
                    NewGameList(stats, generating, onNewGame)
                    SectionLabel("This month", Modifier.padding(top = 6.dp))
                    MonthRow(game, stats, daily)
                }
            }
        }
    }
}

private data class DailyInfo(val date: LocalDate, val difficulty: Difficulty, val streak: Int, val solved: Boolean)

private val dailyDate = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

@Composable
private fun CoverHome(
    game: Game?,
    stats: Stats,
    daily: DailyInfo,
    generating: Difficulty?,
    dailyGenerating: Boolean,
    busy: Boolean,
    onContinue: () -> Unit,
    onNewGame: (Difficulty) -> Unit,
    onDaily: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            Modifier.height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Title(30, Modifier.weight(1f))
            HeaderIcons(onStats, onSettings)
        }
        if (game != null) CoverContinueCard(game, onContinue)
        DailyCard(daily, dailyGenerating, busy, onDaily)
        SectionLabel("New game", Modifier.padding(top = 6.dp))
        NewGameList(stats, generating, onNewGame)
    }
}

@Composable
private fun Title(size: Int, modifier: Modifier = Modifier) {
    Text(
        "Sudoku",
        modifier = modifier,
        color = SudokuTheme.colors.text,
        fontFamily = Roboto,
        fontWeight = FontWeight.Medium,
        fontSize = size.sp,
        letterSpacing = (-0.01).em,
    )
}

@Composable
private fun HeaderIcons(onStats: () -> Unit, onSettings: () -> Unit) {
    RoundIconButton(SudokuIcons.Statistics, "Statistics", onStats)
    RoundIconButton(SudokuIcons.Settings, "Settings", onSettings)
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        color = SudokuTheme.colors.muted,
        fontFamily = Roboto,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
    )
}

private fun mistakesText(n: Int) = when (n) {
    0 -> "No mistakes"
    1 -> "1 mistake"
    else -> "$n mistakes"
}

private fun hintsLeftText(n: Int) = if (n == 1) "1 hint left" else "$n hints left"

@Composable
private fun ContinueLabel() {
    Text(
        "CONTINUE",
        fontFamily = Roboto,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.08.em,
        color = SudokuTheme.colors.onPrimaryContainer,
    )
}

@Composable
private fun DifficultyTitle(d: Difficulty) {
    Text(
        d.name,
        fontFamily = Roboto,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Medium,
        color = SudokuTheme.colors.onPrimaryContainer,
    )
}

@Composable
private fun CoverContinueCard(game: Game, onContinue: () -> Unit) {
    val c = SudokuTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SudokuTheme.cardRadius))
            .background(c.primaryContainer)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ContinueLabel()
                DifficultyTitle(game.difficulty)
                Text(
                    "${formatDuration(game.elapsedMs)} · ${game.filled} of 81 filled · ${mistakesText(game.mistakes).lowercase()}",
                    style = numStyle(14.sp, color = c.onPrimaryContainer),
                )
            }
            RoundIconButton(
                SudokuIcons.Play,
                "Resume game",
                onContinue,
                size = 56.dp,
                background = c.primary,
                tint = c.onPrimary,
            )
        }
        ProgressTrack(game.filled / 81f, Modifier.fillMaxWidth())
    }
}

@Composable
private fun InnerContinueCard(game: Game, onContinue: () -> Unit) {
    val c = SudokuTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SudokuTheme.cardRadius))
            .background(c.primaryContainer)
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        MiniBoard(
            values = game.values,
            givens = game.puzzle.givens,
            size = 196.dp,
            errors = (0 until 81).filter { game.isWrong(it) }.toSet(),
        )
        Column(
            Modifier
                .weight(1f)
                .height(196.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ContinueLabel()
            DifficultyTitle(game.difficulty)
            Text(
                "${formatDuration(game.elapsedMs)} elapsed\n${game.filled} of 81 filled\n" +
                    "${mistakesText(game.mistakes)} · ${hintsLeftText(game.hintsLeft)}",
                style = numStyle(14.sp, color = c.onPrimaryContainer).copy(lineHeight = 20.sp),
            )
            Spacer(Modifier.weight(1f))
            ProgressTrack(game.filled / 81f, Modifier.fillMaxWidth())
            PillButton(
                "Resume",
                onContinue,
                Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DailyCard(daily: DailyInfo, loading: Boolean, busy: Boolean, onDaily: () -> Unit) {
    val c = SudokuTheme.colors
    val subtitle = buildList {
        add(daily.date.format(dailyDate))
        add(daily.difficulty.name)
        if (daily.streak > 0) add("${daily.streak}-day streak")
    }.joinToString(" · ")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SudokuTheme.cardRadius))
            .background(c.container)
            .padding(start = 16.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(SudokuTheme.keyRadius))
                .background(c.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(SudokuIcons.Calendar, contentDescription = null, tint = c.primary, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Daily challenge", fontFamily = Roboto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            Text(subtitle, fontFamily = Roboto, fontSize = 14.sp, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (daily.solved) {
            Row(
                Modifier
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(c.primaryContainer)
                    .padding(horizontal = 16.dp)
                    .semantics { contentDescription = "Daily challenge solved" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(SudokuIcons.Check, contentDescription = null, tint = c.onPrimaryContainer, modifier = Modifier.size(18.dp))
                Text("Solved", fontFamily = Roboto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.onPrimaryContainer)
            }
        } else {
            PillButton(
                "Play",
                onDaily,
                height = 44.dp,
                loading = loading,
                enabled = !busy,
            )
        }
    }
}

private fun cluesText(d: Difficulty) = "${d.clues.first}–${d.clues.last} clues"

private fun bestText(stats: Stats, d: Difficulty) = stats.bestMs(d)?.let { "Best ${formatDuration(it)}" } ?: "No best yet"

@Composable
private fun NewGameList(stats: Stats, generating: Difficulty?, onNewGame: (Difficulty) -> Unit) {
    val c = SudokuTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (d in Difficulty.entries) {
            val shape = RoundedCornerShape(SudokuTheme.keyRadius)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(shape)
                    .background(c.surface)
                    .border(1.dp, c.outline, shape)
                    .clickable(enabled = generating == null, role = Role.Button) { onNewGame(d) }
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(d.name, fontFamily = Roboto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    Text(cluesText(d), fontFamily = Roboto, fontSize = 13.sp, color = c.muted)
                }
                if (generating == d) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text(bestText(stats, d), style = numStyle(13.sp, color = c.muted))
                    Icon(SudokuIcons.ChevronRight, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun DifficultyTile(
    d: Difficulty,
    stats: Stats,
    generating: Difficulty?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = SudokuTheme.colors
    val shape = RoundedCornerShape(SudokuTheme.cardRadius)
    Column(
        modifier
            .height(116.dp)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
            .clickable(enabled = generating == null, role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(d.name, fontFamily = Roboto, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = c.text)
        Text(cluesText(d), fontFamily = Roboto, fontSize = 13.sp, color = c.muted)
        Spacer(Modifier.weight(1f))
        if (generating == d) {
            CircularProgressIndicator(color = c.primary, strokeWidth = 2.5.dp, modifier = Modifier.size(18.dp))
        } else {
            Text(bestText(stats, d), style = numStyle(13.sp, color = c.muted))
        }
    }
}

@Composable
private fun ColumnScope.MonthRow(game: Game?, stats: Stats, daily: DailyInfo) {
    val avgDifficulty = game?.difficulty ?: Difficulty.Medium
    val avg = stats.forDifficulty(avgDifficulty).averageMs
    EqualRow(12.dp, Modifier.fillMaxWidth()) {
        StatTile("Solved", stats.solvedIn(YearMonth.from(daily.date)).toString(), Modifier.weight(1f))
        StatTile("Streak", if (daily.streak == 1) "1 day" else "${daily.streak} days", Modifier.weight(1f))
        StatTile("Avg. ${avgDifficulty.name}", avg?.let(::formatDuration) ?: "—", Modifier.weight(1f))
    }
}

// --- Previews ---

private fun previewGame(): Game {
    val puzzle = Generator.generate(Difficulty.Medium, Random(1))
    val values = puzzle.givens.toMutableList()
    var n = 0
    for (i in 0 until 81) if (values[i] == 0 && n++ % 2 == 0) values[i] = puzzle.solution[i]
    return Game(id = 1, difficulty = Difficulty.Medium, puzzle = puzzle, values = values, mistakes = 1, hintsUsed = 1, elapsedMs = 462_000)
}

private fun previewStats(today: LocalDate) = Stats(
    listOf(
        GameRecord(1, Difficulty.Medium, today.minusDays(1).toString(), 803_000, 0, 0, true, true),
        GameRecord(2, Difficulty.Medium, today.minusDays(2).toString(), 581_000, 1, 1, true, true),
        GameRecord(3, Difficulty.Easy, today.minusDays(3).toString(), 252_000, 0, 0, true, false),
        GameRecord(4, Difficulty.Hard, today.minusDays(4).toString(), 1_085_000, 2, 0, true, false),
    ),
)

@Preview(name = "Home cover", widthDp = 475, heightDp = 751)
@Composable
private fun HomeCoverPreview() {
    val today = LocalDate.of(2026, 12, 1)
    SudokuTheme(darkTheme = false) {
        HomeScreen(previewGame(), previewStats(today), today, null, false, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Home inner", widthDp = 933, heightDp = 704)
@Composable
private fun HomeInnerPreview() {
    val today = LocalDate.of(2026, 12, 1)
    SudokuTheme(darkTheme = false) {
        HomeScreen(previewGame(), previewStats(today), today, Difficulty.Hard, false, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Home cover landscape", widthDp = 751, heightDp = 475)
@Composable
private fun HomeCoverLandscapePreview() {
    val today = LocalDate.of(2026, 12, 1)
    SudokuTheme(darkTheme = false) {
        HomeScreen(previewGame(), previewStats(today), today, null, false, {}, {}, {}, {}, {})
    }
}
