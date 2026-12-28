package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.ScrollInfoProvider
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.lazy.rememberTransformationSpec

// The height of the line of the clock. A list that moved further has a text there.
private val CLOCK_HEIGHT = 18.dp

// The library makes the label pale below the first height and removes it far below that. A list with a little text more
// or less than the display leaves the button there. The gap to the list has the space for the difference.
private val WHOLE_LABEL = 44.dp
private val NO_LABEL = 30.dp
private val NoClock: @Composable () -> Unit = {}

/**
 * Each screen is a list, because with a large font no text fits on a round display. The crown scrolls it. The ring for
 * the [timeLeft] takes the place of the clock.
 */
@Composable
internal fun WatchList(
    edge: EdgeAction?,
    timeLeft: TimeLeft? = null,
    content: WatchListScope.() -> Unit,
) {
    val list = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val clock = if (timeLeft == null) clockAbove(list) else NoClock
    val column: @Composable BoxScope.(PaddingValues) -> Unit = { padding ->
        TransformingLazyColumn(Modifier.fillMaxSize(), list, padding) { WatchListScope(this, spec).content() }
        timeLeft?.let { TimeRing(it) }
    }
    if (edge == null) {
        ScreenScaffold(scrollState = list, timeText = clock, content = column)
    } else {
        ScreenScaffold(scrollState = list, edgeButton = { Edge(edge) }, timeText = clock, content = column)
    }
}

// Wear OS shows the clock again after some time without a scroll, also above the text of a scrolled list. Null is the
// clock of the app. It moves away with the first part of a scroll.
@Composable
private fun clockAbove(list: TransformingLazyColumnState): (@Composable () -> Unit)? {
    val limit = with(LocalDensity.current) { CLOCK_HEIGHT.toPx() }
    val isScrolled by remember(list, limit) {
        val scroll = ScrollInfoProvider(list)
        derivedStateOf { scroll.isScrollAwayValid && !(scroll.anchorItemOffset <= limit) }
    }
    return if (isScrolled) NoClock else null
}

@Composable
private fun Edge(action: EdgeAction) {
    EdgeButton(
        onClick = action.onClick,
        modifier =
            Modifier
                .withWholeLabel()
                .announced(action.isAnnounced)
                .semantics { action.result?.let { stateDescription = it } },
        buttonSize = EdgeButtonSize.Medium,
        enabled = action.isEnabled,
    ) { ShrunkLine(action.label) }
}

private fun Modifier.withWholeLabel(): Modifier =
    layout { measurable, constraints ->
        val free = constraints.maxHeight
        val isPale = constraints.hasBoundedHeight && free >= NO_LABEL.roundToPx() && free < WHOLE_LABEL.roundToPx()
        val height = if (isPale) WHOLE_LABEL.roundToPx() else free
        val button = measurable.measure(constraints.copy(maxHeight = height))
        val shown = button.height.coerceAtMost(free)
        layout(width = button.width, height = shown) { button.place(x = 0, y = shown - button.height) }
    }

// The button is too narrow for a long word with a large font.
@Composable
private fun ShrunkLine(text: String) {
    val style = LocalTextStyle.current
    BasicText(
        text = text,
        style = style.copy(color = LocalContentColor.current),
        maxLines = 1,
        autoSize =
            TextAutoSize.StepBased(
                minFontSize = MaterialTheme.typography.bodyExtraSmall.fontSize,
                maxFontSize = style.fontSize,
            ),
    )
}
