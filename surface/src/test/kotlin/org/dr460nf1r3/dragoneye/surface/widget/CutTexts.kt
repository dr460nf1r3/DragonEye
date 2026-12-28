package org.dr460nf1r3.dragoneye.surface.widget

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

/** The title and the names come from the user and have any length, so they can end with an ellipsis. */
internal val CAN_END: Set<String> =
    (SEVERAL.values.mapNotNull { it.name } + listOf(SINGLE, SEVERAL, GERMAN_VALUES).map { it.title }).toSet()

/** Each text of the widget that a user cannot read to its end, with the reason. */
internal fun View.cutTexts(canEnd: Set<String> = CAN_END): List<String> =
    descendants().filterIsInstance<TextView>().flatMap { text -> text.problems(this, canEnd) }.toList()

private fun TextView.problems(
    root: View,
    canEnd: Set<String>,
): List<String> {
    val lines = (0 until layout.lineCount).map { layout.getLineStart(it) to layout.getLineEnd(it) }
    val isEnded = (0 until layout.lineCount).any { layout.getEllipsisCount(it) > 0 }
    val isWordSplit =
        lines.dropLast(1).any { (_, end) -> text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit() }
    return buildList {
        if (layout.height > height || !isInside(root)) add("$text: no space")
        if (isEnded && text.toString() !in canEnd) add("$text: ends with an ellipsis")
        if (isWordSplit) add("$text: a word has two lines")
    }
}

// The padding of each area counts too, because a text on it has unequal margins.
private fun View.isInside(root: View): Boolean {
    val area = Rect(0, 0, width, height)
    var view = this
    while (view !== root) {
        val parent = view.parent as ViewGroup
        area.offset(view.left, view.top)
        val space =
            Rect(
                parent.paddingLeft,
                parent.paddingTop,
                parent.width - parent.paddingRight,
                parent.height - parent.paddingBottom,
            )
        if (!space.contains(area)) return false
        view = parent
    }
    return true
}
