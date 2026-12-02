package eu.monniot.sudoku.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The icons of the design canvas, from its 24×24 SVG paths. Tint them with
 * `Icon(tint = …)`; the black here is only a placeholder.
 */
object SudokuIcons {
    val Back = stroke("Back", "M15 18l-6-6 6-6")
    val ChevronRight = stroke("ChevronRight", "M9 6l6 6-6 6")
    val Pause = stroke("Pause", "M9 5v14", "M15 5v14", width = 2.4f)
    val Play = fill("Play", "M8 5.5v13a1 1 0 0 0 1.5.86l10.5-6.5a1 1 0 0 0 0-1.72L9.5 4.64A1 1 0 0 0 8 5.5z")
    val Undo = stroke("Undo", "M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
    val Erase = stroke(
        "Erase",
        "M20 20H9l-4.6-4.6a1.5 1.5 0 0 1 0-2.1l9-9a1.5 1.5 0 0 1 2.1 0l4.1 4.1a1.5 1.5 0 0 1 0 2.1L11 20",
        "M8.5 9.5l6 6",
    )
    val Notes = stroke("Notes", "M4 20h4L19 9l-4-4L4 16z", "M13.5 6.5l4 4")
    val Hint = stroke(
        "Hint",
        "M9 18h6",
        "M10 21h4",
        "M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.2 1 2V16h5v-.1c0-.8.4-1.5 1-2A6 6 0 0 0 12 3z",
    )
    val Statistics = stroke("Statistics", "M5 20V11", "M12 20V5", "M19 20v-6")
    val Settings = stroke(
        "Settings",
        "M4 7h9", "M17 7h3", circle(15f, 7f, 2f),
        "M4 12h3", "M11 12h9", circle(9f, 12f, 2f),
        "M4 17h11", "M19 17h1", circle(17f, 17f, 2f),
    )
    val Calendar = stroke(
        "Calendar",
        "M6 5h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z",
        "M4 10h16", "M9 3v4", "M15 3v4",
    )
    val Check = stroke("Check", "M5 12.5l4.5 4.5L19 7.5", width = 2.4f)
    val Flame = stroke("Flame", "M12 3c1 3 5 5 5 10a5 5 0 0 1-10 0c0-2 1-3.5 2-4.5 0 2 1 3 2 3 0-3-1-5 1-8.5z")

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun builder(name: String) = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )

    private fun stroke(name: String, vararg paths: String, width: Float = 2f): ImageVector =
        builder(name).apply {
            for (p in paths) {
                addPath(
                    pathData = addPathNodes(p),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    private fun fill(name: String, path: String): ImageVector =
        builder(name).apply { addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)) }.build()
}
