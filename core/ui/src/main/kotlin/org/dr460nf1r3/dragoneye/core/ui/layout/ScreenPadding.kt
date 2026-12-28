package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val READABLE_WIDTH = 720.dp

/**
 * The space around the content of a screen below its top bar. The [insets] are the ones of the scaffold, and content
 * that ends at the bottom stays above the navigation bar. A button that floats there has the height [buttonHeight].
 */
@Composable
@ReadOnlyComposable
public fun screenPadding(
    insets: PaddingValues,
    buttonHeight: Dp = 0.dp,
): PaddingValues {
    val direction = LocalLayoutDirection.current
    val spacing = MaterialTheme.spacing
    val button = if (buttonHeight > 0.dp) buttonHeight + spacing.screenMargin else 0.dp
    return PaddingValues(
        start = insets.calculateStartPadding(direction) + spacing.screenMargin,
        top = spacing.contentTop,
        end = insets.calculateEndPadding(direction) + spacing.screenMargin,
        bottom = insets.calculateBottomPadding() + button + spacing.screenMargin,
    )
}

/** Lines of text and rows are not longer on a wide window. The content starts below the title of the screen. */
public fun Modifier.readableWidth(): Modifier = widthIn(max = READABLE_WIDTH)

/**
 * The space above one of several elements in a lazy list, which has no space above the first. An arrangement would add
 * the same space around the headings.
 */
public fun Modifier.gapAbove(
    index: Int,
    gap: Dp,
): Modifier = if (index == 0) this else padding(top = gap)
