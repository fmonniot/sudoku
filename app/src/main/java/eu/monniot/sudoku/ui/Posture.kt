package eu.monniot.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.monniot.sudoku.ui.theme.SudokuTheme

/**
 * Which of the designed layouts a window gets. On the Fold 8 the cover screen is
 * ~475 dp wide (~700×400 dp of content when turned sideways); the inner screen is
 * ~933×704 dp in landscape and ~704×933 dp in portrait. Anything narrower than
 * 600 dp (phones, split screen) uses the cover layout.
 */
enum class Posture {
    /** Cover screen: one column. */
    Cover,

    /** A short landscape window (under 480 dp tall), such as the cover screen turned sideways: two panes. */
    CoverLandscape,

    /** Inner screen, landscape: two side-by-side panes. */
    InnerLandscape,

    /** Inner screen, portrait: two stacked panes. */
    InnerPortrait,
}

class ScreenScope(
    private val box: BoxWithConstraintsScope,
    val posture: Posture,
) : BoxWithConstraintsScope by box

/**
 * Fills the window with the background colour, keeps content clear of the system
 * bars and the camera cutout, and tells [content] which posture to lay out for.
 */
@Composable
fun AdaptiveScreen(content: @Composable ScreenScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(SudokuTheme.colors.bg),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val posture = when {
                maxWidth < 600.dp -> Posture.Cover
                maxWidth >= maxHeight && maxHeight < 480.dp -> Posture.CoverLandscape
                maxWidth >= maxHeight -> Posture.InnerLandscape
                else -> Posture.InnerPortrait
            }
            ScreenScope(this, posture).content()
        }
    }
}
