package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.screenTitle
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// A long name first gets smaller, so more of it is visible, and only then ends with an ellipsis.
@Composable
internal fun BarTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.screenTitle
    Text(
        text = text,
        style = style,
        autoSize =
            TextAutoSize.StepBased(
                minFontSize = MaterialTheme.typography.titleLarge.fontSize,
                maxFontSize = style.fontSize,
            ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * The width of the [title] in its smallest size. The bar measures its actions first and gives them its whole width, so
 * they must know what the title and the [titleMargins] need.
 */
@Composable
internal fun smallestTitle(title: String): Dp {
    val type = MaterialTheme.typography
    val measurer = rememberTextMeasurer()
    val style = type.screenTitle.copy(fontSize = type.titleLarge.fontSize)
    val width = remember(measurer, title, style) { measurer.measure(title, style, maxLines = 1).size.width }
    return with(LocalDensity.current) { width.toDp() }
}

@Composable
@ReadOnlyComposable
internal fun titleMargins(hasBack: Boolean): Dp {
    val start = if (hasBack) LocalMinimumInteractiveComponentSize.current else 0.dp
    return start + MaterialTheme.spacing.screenMargin * 2
}
