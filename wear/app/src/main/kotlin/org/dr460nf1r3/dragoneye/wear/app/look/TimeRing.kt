package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.CircularProgressIndicatorDefaults

// The button at the lower edge is between the two ends.
private const val START = 140f
private const val END = 40f

/** How much of a time is left, with the [description] for TalkBack. */
internal data class TimeLeft(
    val share: Float,
    val description: String,
)

/** Shows the time at the edge of the display, because no number fits into the button with a large font. */
@Composable
internal fun TimeRing(time: TimeLeft) {
    CircularProgressIndicator(
        progress = { time.share },
        modifier =
            Modifier
                .fillMaxSize()
                .padding(CircularProgressIndicatorDefaults.FullScreenPadding)
                .semantics { contentDescription = time.description },
        startAngle = START,
        endAngle = END,
        strokeWidth = CircularProgressIndicatorDefaults.smallStrokeWidth,
    )
}
