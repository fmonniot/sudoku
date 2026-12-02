package eu.monniot.sudoku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.monniot.sudoku.ui.theme.CenteredDigits
import eu.monniot.sudoku.ui.theme.Roboto
import eu.monniot.sudoku.ui.theme.SudokuTheme

/** Text style with tabular figures, for times and counts. */
fun numStyle(size: TextUnit, weight: FontWeight = FontWeight.Normal, color: Color = Color.Unspecified) =
    TextStyle(fontFamily = Roboto, fontSize = size, fontWeight = weight, color = color, fontFeatureSettings = "tnum")

/** A 48 dp round icon button, as in the canvas headers. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    background: Color = Color.Transparent,
    tint: Color = SudokuTheme.colors.text,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/**
 * A pill-shaped button. While [loading] it shows a spinner instead of its label
 * and ignores taps.
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    container: Color = SudokuTheme.colors.primary,
    content: Color = SudokuTheme.colors.onPrimary,
    fontSize: TextUnit = 15.sp,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .height(height)
            .clip(CircleShape)
            .background(container)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = content, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(text, color = content, fontFamily = Roboto, fontWeight = FontWeight.SemiBold, fontSize = fontSize)
        }
    }
}

/** A rounded tile with a small muted label above a large number. */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueSize: TextUnit = 24.sp,
    centered: Boolean = false,
    height: Dp? = null,
) {
    val c = SudokuTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(SudokuTheme.keyRadius))
            .background(c.container)
            .then(if (height != null) Modifier.height(height) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            // Read label and value together ("Games played, 4").
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Text(label, color = c.muted, fontSize = 13.sp, fontFamily = Roboto, maxLines = 1)
        Text(value, style = numStyle(valueSize, FontWeight.Medium, c.text), maxLines = 1)
    }
}

/** Rows of equally wide children with a gap, like a CSS `repeat(n, 1fr)` grid row. */
@Composable
fun EqualRow(gap: Dp, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), content = content)
}

/** The thin progress bar of the Continue card. */
@Composable
fun ProgressTrack(progress: Float, modifier: Modifier = Modifier) {
    val c = SudokuTheme.colors
    Box(
        modifier
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(c.track),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawRect(c.primary, size = size.copy(width = size.width * progress.coerceIn(0f, 1f)))
                },
        )
    }
}

/**
 * A non-interactive 9×9 board. [values] holds 81 digits (0 = empty); cells whose
 * [givens] entry is non-zero use the given colour and weight. Cells listed in
 * [errors] use the error colours.
 */
@Composable
fun MiniBoard(
    values: List<Int>,
    givens: List<Int>,
    size: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = 8.dp,
    thickWidth: Dp = 1.5.dp,
    errors: Set<Int> = emptySet(),
    fontScale: Float = 0.55f,
) {
    val c = SudokuTheme.colors
    val shape = RoundedCornerShape(radius)
    val fontSize = with(LocalDensity.current) { (size / 9 * fontScale).toSp() }
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(c.surface)
            .drawWithContent {
                drawContent()
                val cell = this.size.width / 9f
                val thin = 1.dp.toPx()
                val thick = thickWidth.toPx()
                for (k in 1..8) {
                    if (k % 3 == 0) continue
                    val p = k * cell
                    drawLine(c.thinLine, Offset(p, 0f), Offset(p, this.size.height), thin)
                    drawLine(c.thinLine, Offset(0f, p), Offset(this.size.width, p), thin)
                }
                for (k in listOf(3, 6)) {
                    val p = k * cell
                    drawLine(c.thickLine, Offset(p, 0f), Offset(p, this.size.height), thick)
                    drawLine(c.thickLine, Offset(0f, p), Offset(this.size.width, p), thick)
                }
            }
            .border(2.dp, c.thickLine, shape),
    ) {
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until 9) {
                Row(Modifier.weight(1f)) {
                    for (col in 0 until 9) {
                        val i = r * 9 + col
                        val v = values[i]
                        val given = givens[i] != 0
                        val wrong = i in errors
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(if (wrong) c.errorBg else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (v != 0) {
                                Text(
                                    v.toString(),
                                    style = CenteredDigits.copy(
                                        fontSize = fontSize,
                                        fontWeight = if (given) FontWeight.Medium else FontWeight.Normal,
                                        color = when {
                                            wrong -> c.error
                                            given -> c.given
                                            else -> c.entered
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
