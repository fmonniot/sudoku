package eu.monniot.sudoku.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.monniot.sudoku.data.GameRecord
import eu.monniot.sudoku.data.Settings
import eu.monniot.sudoku.data.Stats
import eu.monniot.sudoku.data.ThemeMode
import eu.monniot.sudoku.data.Toggle
import eu.monniot.sudoku.data.formatDuration
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.ui.AdaptiveScreen
import eu.monniot.sudoku.ui.Posture
import eu.monniot.sudoku.ui.components.EqualRow
import eu.monniot.sudoku.ui.components.RoundIconButton
import eu.monniot.sudoku.ui.components.StatTile
import eu.monniot.sudoku.ui.components.numStyle
import eu.monniot.sudoku.ui.theme.Roboto
import eu.monniot.sudoku.ui.theme.SudokuIcons
import eu.monniot.sudoku.ui.theme.SudokuTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StatsScreen(
    stats: Stats,
    settings: Settings,
    /** Cover screen only: open on the Settings tab instead of Statistics. */
    startOnSettings: Boolean,
    today: LocalDate,
    onBack: () -> Unit,
    onToggle: (Toggle, Boolean) -> Unit,
    onTheme: (ThemeMode) -> Unit,
) {
    var onSettingsTab by rememberSaveable { mutableStateOf(startOnSettings) }
    var difficultyName by rememberSaveable { mutableStateOf(Difficulty.Medium.name) }
    val difficulty = Difficulty.valueOf(difficultyName)

    AdaptiveScreen {
        val half = maxWidth / 2
        val fullHeight = maxHeight
        val currentPosture = posture
        when (currentPosture) {
            // Both panes scroll, so the short cover landscape window shares this layout.
            Posture.InnerLandscape, Posture.CoverLandscape -> Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .width(half)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, top = 12.dp, end = 28.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Header("Statistics", onBack)
                    StatsContent(stats, today, difficulty) { difficultyName = it.name }
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 32.dp, top = 12.dp, end = 36.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(Modifier.height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Settings", fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = SudokuTheme.colors.text)
                    }
                    SettingsList(settings, onToggle, onTheme)
                }
            }
            Posture.Cover, Posture.InnerPortrait -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxHeight()
                        .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Header(if (onSettingsTab) "Settings" else "Statistics", onBack)
                    TabToggle(onSettingsTab) { onSettingsTab = it }
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (onSettingsTab) {
                            SettingsList(settings, onToggle, onTheme)
                        } else {
                            StatsContent(stats, today, difficulty) { difficultyName = it.name }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(
        Modifier.height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RoundIconButton(SudokuIcons.Back, "Back to home", onBack)
        Text(title, fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = SudokuTheme.colors.text)
    }
}

@Composable
private fun TabToggle(settingsSelected: Boolean, onSelect: (Boolean) -> Unit) {
    val c = SudokuTheme.colors
    EqualRow(
        4.dp,
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(c.container)
            .padding(4.dp),
    ) {
        for ((label, isSettings) in listOf("Statistics" to false, "Settings" to true)) {
            val selected = settingsSelected == isSettings
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (selected) c.surface else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab) { onSelect(isSettings) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontFamily = Roboto,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (selected) c.text else c.muted,
                )
            }
        }
    }
}

@Composable
private fun StatsContent(stats: Stats, today: LocalDate, difficulty: Difficulty, onDifficulty: (Difficulty) -> Unit) {
    val c = SudokuTheme.colors
    val ds = stats.forDifficulty(difficulty)
    val streak = stats.dailyStreak(today)

    EqualRow(8.dp, Modifier.fillMaxWidth()) {
        for (d in Difficulty.entries) {
            val selected = d == difficulty
            val shape = RoundedCornerShape(SudokuTheme.keyRadius)
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(shape)
                    .background(if (selected) c.primary else Color.Transparent)
                    .border(1.dp, if (selected) c.primary else c.outline, shape)
                    .selectable(selected = selected, role = Role.RadioButton) { onDifficulty(d) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    d.name,
                    fontFamily = Roboto,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = if (selected) c.onPrimary else c.text,
                )
            }
        }
    }

    val tiles = listOf(
        "Games played" to ds.played.toString(),
        "Solved" to (ds.solvedPercent?.let { "$it%" } ?: "—"),
        "Best time" to (ds.bestMs?.let(::formatDuration) ?: "—"),
        "Average time" to (ds.averageMs?.let(::formatDuration) ?: "—"),
    )
    for (pair in tiles.chunked(2)) {
        EqualRow(10.dp, Modifier.fillMaxWidth()) {
            for ((label, value) in pair) {
                StatTile(
                    label,
                    value,
                    Modifier.weight(1f),
                    valueSize = 26.sp,
                    height = 76.dp,
                )
            }
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SudokuTheme.cardRadius))
            .background(c.primaryContainer)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(SudokuIcons.Flame, contentDescription = null, tint = c.onPrimaryContainer, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (streak.current > 0) "${streak.current}-day daily streak" else "No daily streak yet",
                fontFamily = Roboto,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = c.onPrimaryContainer,
            )
            val longest = "Longest: ${days(streak.longest)}"
            Text(
                if (streak.current > 0 && !stats.dailySolved(today)) "$longest · ends at midnight if you skip today" else longest,
                fontFamily = Roboto,
                fontSize = 14.sp,
                color = c.onPrimaryContainer,
            )
        }
    }

    Column {
        Text(
            "Recent ${difficulty.name.lowercase()} games",
            Modifier.padding(bottom = 2.dp),
            fontFamily = Roboto,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = c.muted,
        )
        if (ds.recent.isEmpty()) {
            Text(
                "No games yet",
                Modifier.padding(vertical = 12.dp),
                fontFamily = Roboto,
                fontSize = 15.sp,
                color = c.muted,
            )
        }
        for (g in ds.recent) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(whenLabel(g.localDate, today), Modifier.weight(1f), fontFamily = Roboto, fontSize = 15.sp, color = c.text)
                Text(noteFor(g), fontFamily = Roboto, fontSize = 13.sp, color = c.muted)
                Text(
                    if (g.solved) formatDuration(g.timeMs) else "—",
                    Modifier.width(56.dp),
                    style = numStyle(15.sp, FontWeight.Medium, c.text),
                    textAlign = TextAlign.End,
                )
            }
            HorizontalDivider(color = c.outline, thickness = 1.dp)
        }
    }
}

private fun days(n: Int) = if (n == 1) "1 day" else "$n days"

private val shortDate = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

private fun whenLabel(date: LocalDate, today: LocalDate) = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(shortDate)
}

private fun plural(n: Int, word: String) = if (n == 1) "1 $word" else "$n ${word}s"

private fun noteFor(g: GameRecord): String {
    val outcome = when {
        !g.solved -> "Out of mistakes"
        g.mistakes == 0 && g.hints == 0 -> "No mistakes"
        else -> listOfNotNull(
            if (g.mistakes > 0) plural(g.mistakes, "mistake") else null,
            if (g.hints > 0) plural(g.hints, "hint") else null,
        ).joinToString(" · ")
    }
    return if (g.daily) "Daily · $outcome" else outcome
}

@Composable
private fun SettingsList(settings: Settings, onToggle: (Toggle, Boolean) -> Unit, onTheme: (ThemeMode) -> Unit) {
    val c = SudokuTheme.colors
    Column {
        for (toggle in Toggle.entries) {
            val enabled = toggle.enabledIn(settings)
            val checked = enabled && toggle.valueIn(settings)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .alpha(if (enabled) 1f else 0.45f)
                    .toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = { onToggle(toggle, it) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(toggle.label, Modifier.weight(1f), fontFamily = Roboto, fontSize = 15.sp, color = c.text)
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    enabled = enabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = c.onPrimary,
                        checkedTrackColor = c.primary,
                        checkedBorderColor = c.primary,
                        uncheckedThumbColor = c.muted,
                        uncheckedTrackColor = c.containerHigh,
                        uncheckedBorderColor = c.outline,
                        disabledUncheckedThumbColor = c.muted,
                        disabledUncheckedTrackColor = c.containerHigh,
                        disabledUncheckedBorderColor = c.outline,
                    ),
                )
            }
            HorizontalDivider(color = c.outline, thickness = 1.dp)
        }
        ThemeRow(settings.theme, onTheme)
    }
}

@Composable
private fun ThemeRow(theme: ThemeMode, onTheme: (ThemeMode) -> Unit) {
    val c = SudokuTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clickable(role = Role.DropdownList) { open = true },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("App theme", Modifier.weight(1f), fontFamily = Roboto, fontSize = 15.sp, color = c.text)
            Text(theme.label, fontFamily = Roboto, fontSize = 14.sp, color = c.muted)
            Icon(SudokuIcons.ChevronRight, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp))
        }
        Box(Modifier.align(Alignment.TopEnd)) {
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                for (mode in ThemeMode.entries) {
                    DropdownMenuItem(
                        text = { Text(mode.label, fontFamily = Roboto) },
                        onClick = {
                            open = false
                            onTheme(mode)
                        },
                        trailingIcon = if (mode == theme) {
                            { Icon(SudokuIcons.Check, contentDescription = "Selected", tint = c.primary, modifier = Modifier.size(20.dp)) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

// --- Previews ---

private fun previewStats(today: LocalDate) = Stats(
    listOf(
        GameRecord(1, Difficulty.Medium, today.minusDays(4).toString(), 803_000, 0, 0, true, false),
        GameRecord(2, Difficulty.Medium, today.minusDays(3).toString(), 0, 3, 0, false, false),
        GameRecord(3, Difficulty.Hard, today.minusDays(2).toString(), 1_360_000, 0, 0, true, true),
        GameRecord(4, Difficulty.Medium, today.minusDays(1).toString(), 891_000, 0, 0, true, true),
        GameRecord(5, Difficulty.Medium, today.toString(), 728_000, 1, 1, true, false),
    ),
)

@Preview(name = "Stats cover", widthDp = 475, heightDp = 751)
@Composable
private fun StatsCoverPreview() {
    val today = LocalDate.of(2026, 12, 1)
    SudokuTheme(darkTheme = false) {
        StatsScreen(previewStats(today), Settings(), false, today, {}, { _, _ -> }, {})
    }
}

@Preview(name = "Settings cover", widthDp = 475, heightDp = 751)
@Composable
private fun SettingsCoverPreview() {
    val today = LocalDate.of(2026, 12, 1)
    SudokuTheme(darkTheme = false) {
        StatsScreen(previewStats(today), Settings(showMistakes = false), true, today, {}, { _, _ -> }, {})
    }
}

@Preview(name = "Stats inner", widthDp = 933, heightDp = 704)
@Composable
private fun StatsInnerPreview() {
    val today = LocalDate.of(2026, 12, 1)
    SudokuTheme(darkTheme = false) {
        StatsScreen(previewStats(today), Settings(), false, today, {}, { _, _ -> }, {})
    }
}
