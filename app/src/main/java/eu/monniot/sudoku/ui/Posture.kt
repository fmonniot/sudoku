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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.monniot.sudoku.ui.theme.SudokuTheme

/**
 * Which of the designed layouts a window gets. On the Fold 8 the cover screen is
 * ~475 dp wide; the inner screen is ~933×704 dp in landscape and ~704×933 dp in
 * portrait. Anything narrower than 600 dp (phones, split screen) uses the cover layout.
 */
enum class Posture {
    /** Cover screen: one column. */
    Cover,

    /** Inner screen, landscape: two side-by-side halves split at the hinge. */
    InnerLandscape,

    /** Inner screen, portrait or tabletop: two stacked halves split at the hinge. */
    InnerPortrait;

    val isInner: Boolean get() = this != Cover
}

class ScreenScope(
    private val box: BoxWithConstraintsScope,
    val posture: Posture,
    /**
     * Distance from the top of the content area to the hinge (the vertical middle of
     * the window). Only meaningful for [Posture.InnerPortrait].
     */
    val hingeY: Dp,
) : BoxWithConstraintsScope by box

/**
 * Fills the window with the background colour, keeps content clear of the system
 * bars and the camera cutout, and tells [content] which posture to lay out for.
 */
@Composable
fun AdaptiveScreen(content: @Composable ScreenScope.() -> Unit) {
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val density = LocalDensity.current
    val topInset = WindowInsets.safeDrawing.getTop(density)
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
                maxWidth >= maxHeight -> Posture.InnerLandscape
                else -> Posture.InnerPortrait
            }
            val hingeY = with(density) { (windowHeightPx / 2 - topInset).coerceAtLeast(0).toDp() }
            ScreenScope(this, posture, hingeY).content()
        }
    }
}
