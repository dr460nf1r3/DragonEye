package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.style.TextAlign

/**
 * A text on a plane. The [size] of its letters and its [width] are in units of the plane. With [ALL_LINES], a word that
 * is longer than the width makes the text wider.
 */
@Immutable
internal data class PlaneText(
    val text: String,
    val size: Float,
    val width: Float,
    val lines: Int = 1,
    val align: TextAlign = TextAlign.Center,
) {
    companion object {
        const val ALL_LINES: Int = Int.MAX_VALUE
    }
}
