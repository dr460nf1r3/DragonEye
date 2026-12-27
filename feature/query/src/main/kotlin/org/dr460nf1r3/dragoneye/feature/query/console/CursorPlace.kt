package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

// The padding of the editor and a gap, so the list does not cover the edge of a query with one line.
private val GAP = 18.dp

/** Knows where the cursor of the editor is, so the list can be below it. */
@Stable
internal class CursorPlace {
    /** The scroll of the text inside the editor. */
    val scroll = ScrollState(initial = 0)
    var layout: TextLayoutResult? by mutableStateOf(null)
    private var area by mutableStateOf(Offset.Zero)
    private var text by mutableStateOf(Offset.Zero)

    /** For the parent of both the editor and the list. */
    fun Modifier.cursorArea(): Modifier = onGloballyPositioned { area = it.positionInRoot() }

    /** For the text of the editor without its padding. */
    fun Modifier.cursorText(): Modifier = onGloballyPositioned { text = it.positionInRoot() }

    /** The lower end of the cursor in the area. The layout can be older than the text by one frame. */
    fun below(cursor: Int): Offset {
        val line = layout?.run { getCursorRect(cursor.coerceIn(0..layoutInput.text.length)) }
        return text - area + Offset(x = line?.left ?: 0f, y = (line?.bottom ?: 0f) - scroll.value)
    }
}

/** Fills the area, and the content is below the [cursor] as far as the area has space. */
internal fun Modifier.belowCursor(cursor: () -> Offset): Modifier =
    layout { measurable, constraints ->
        val place = cursor()
        val top = (place.y.toInt() + GAP.roundToPx()).coerceIn(0..constraints.maxHeight)
        val content =
            measurable.measure(
                Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight - top),
            )
        layout(width = constraints.maxWidth, height = constraints.maxHeight) {
            content.place(x = place.x.toInt().coerceIn(0..constraints.maxWidth - content.width), y = top)
        }
    }
