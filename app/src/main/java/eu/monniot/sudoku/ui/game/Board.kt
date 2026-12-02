package eu.monniot.sudoku.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.monniot.sudoku.data.Settings
import eu.monniot.sudoku.engine.Grid
import eu.monniot.sudoku.game.Game
import eu.monniot.sudoku.ui.theme.CenteredDigits
import eu.monniot.sudoku.ui.theme.SudokuColors
import eu.monniot.sudoku.ui.theme.SudokuTheme

/** The interactive 9×9 board, [size] wide and tall. */
@Composable
fun Board(
    game: Game,
    settings: Settings,
    size: Dp,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = SudokuTheme.colors
    val shape = RoundedCornerShape(SudokuTheme.boardRadius)
    val cell = (size - 4.dp) / 9
    // Digit sizes from the canvas (25 sp in a 47 dp cell), kept independent of the
    // system font scale so digits always fit their cell.
    val fontScale = LocalDensity.current.fontScale
    val digitSize = (cell.value * 0.54f / fontScale).sp
    val noteSize = (cell.value * 0.22f / fontScale).sp

    val sel = game.selected
    val selValue = sel?.let { game.values[it] } ?: 0
    val peers = remember(sel, settings.highlightPeers) {
        if (sel != null && settings.highlightPeers) Grid.peers[sel].toSet() else emptySet()
    }
    val noClick = remember { MutableInteractionSource() }

    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(c.surface)
            .border(2.dp, c.thickLine, shape)
            .padding(2.dp)
            .drawWithContent {
                drawContent()
                drawGridLines(c)
            },
    ) {
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until 9) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until 9) {
                        val i = r * 9 + col
                        val v = game.values[i]
                        val given = game.isGiven(i)
                        val showError = settings.showMistakes && game.isWrong(i)
                        val bg = when {
                            i == sel -> c.selected
                            showError -> c.errorBg
                            settings.highlightSameDigits && selValue != 0 && v == selValue -> c.sameDigit
                            i in peers -> c.peer
                            else -> c.surface
                        }
                        val notes = if (v == 0) game.notesOf(i) else emptyList()
                        val description = buildString {
                            append("Row ${r + 1}, column ${col + 1}: ")
                            append(
                                when {
                                    v != 0 && given -> "$v, given"
                                    v != 0 && showError -> "$v, mistake"
                                    v != 0 -> "$v"
                                    notes.isNotEmpty() -> "notes ${notes.joinToString(" ")}"
                                    else -> "empty"
                                },
                            )
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(bg)
                                .clickable(
                                    interactionSource = noClick,
                                    indication = null,
                                    role = Role.Button,
                                ) { onSelect(i) }
                                .semantics {
                                    contentDescription = description
                                    selected = i == sel
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                v != 0 -> Text(
                                    text = v.toString(),
                                    style = CenteredDigits,
                                    fontSize = digitSize,
                                    fontWeight = if (given) FontWeight.Medium else FontWeight.Normal,
                                    color = when {
                                        showError -> c.error
                                        given -> c.given
                                        else -> c.entered
                                    },
                                    modifier = if (showError) Modifier.wavyUnderline(c.error, cell) else Modifier,
                                )

                                notes.isNotEmpty() -> Notes(
                                    notes = notes,
                                    highlight = if (settings.highlightSameDigits) selValue else 0,
                                    fontSize = noteSize,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Notes(notes: List<Int>, highlight: Int, fontSize: androidx.compose.ui.unit.TextUnit) {
    val c = SudokuTheme.colors
    Column(Modifier.fillMaxSize().padding(2.dp)) {
        for (r in 0 until 3) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0 until 3) {
                    val d = r * 3 + col + 1
                    Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (d in notes) {
                            val hl = d == highlight
                            Text(
                                text = d.toString(),
                                style = CenteredDigits,
                                fontSize = fontSize,
                                fontWeight = if (hl) FontWeight.Bold else FontWeight.Medium,
                                color = if (hl) c.entered else c.note,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawGridLines(c: SudokuColors) {
    val step = size.width / 9
    val thin = 1.dp.toPx()
    val thick = 2.dp.toPx()
    for (k in 1 until 9) {
        if (k % 3 == 0) continue
        val p = step * k
        drawLine(c.thinLine, Offset(p, 0f), Offset(p, size.height), thin)
        drawLine(c.thinLine, Offset(0f, p), Offset(size.width, p), thin)
    }
    for (k in listOf(3, 6)) {
        val p = step * k
        drawLine(c.thickLine, Offset(p, 0f), Offset(p, size.height), thick)
        drawLine(c.thickLine, Offset(0f, p), Offset(size.width, p), thick)
    }
}

/** The canvas marks wrong digits with a wavy underline in the error colour. */
private fun Modifier.wavyUnderline(color: Color, cell: Dp): Modifier = drawBehind {
    val width = cell.toPx() * 0.42f
    val amp = 1.2.dp.toPx()
    val wave = 4.dp.toPx()
    val y = size.height + 2.dp.toPx()
    val start = (size.width - width) / 2
    val path = Path().apply {
        moveTo(start, y)
        var x = start
        var up = true
        while (x < start + width) {
            quadraticTo(x + wave / 4, if (up) y - amp * 2 else y + amp * 2, x + wave / 2, y)
            x += wave / 2
            up = !up
        }
    }
    drawPath(path, color, style = Stroke(width = 1.5.dp.toPx()))
}
