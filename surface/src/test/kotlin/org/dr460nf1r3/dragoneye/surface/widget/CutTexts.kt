package org.dr460nf1r3.dragoneye.surface.widget

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.dr460nf1r3.dragoneye.core.surface.StatValue

private const val ELLIPSIS = "\u2026"

// The title and the names come from the user and have any length, so they can end with an ellipsis.
private val CAN_END: Set<String> =
    (
        (SEVERAL.values + REVERSED_VALUES.values).mapNotNull { it.name } +
            listOf(SINGLE, SEVERAL, GERMAN_VALUES).map { it.title } +
            listOf(THREE_LINES, MANY_LINES).flatMap { chart ->
                chart.data.frames.map { it.fields.last().name } + chart.panel.title
            }
    ).toSet()

/** Each text of the widget that a user cannot read to its end, with the reason. */
internal fun View.cutTexts(): List<String> =
    descendants().filterIsInstance<TextView>().flatMap { text -> text.problems(this) }.toList()

/** The texts as a user sees them, so one without space has an ellipsis in place of its end. */
internal fun View.shownTexts(): List<String> =
    descendants().filterIsInstance<TextView>().map { it.shownText() }.toList()

private fun TextView.shownText(): String {
    val last = layout.lineCount - 1
    val end = layout.getLineStart(last) + layout.getEllipsisStart(last)
    val isEnded = layout.getEllipsisCount(last) > 0
    return if (isEnded) text.substring(startIndex = 0, endIndex = end) + ELLIPSIS else text.toString()
}

/** Several values need names that a user can tell apart, and each hidden value counts in the number of them. */
internal fun View.valueProblems(values: List<StatValue>): List<String> {
    val texts = shownTexts()
    val shown = values.filter { it.text in texts }
    val hidden = values.size - shown.size
    val names = shown.map { value -> texts.filter { value.isNamedBy(it) } }
    return buildList {
        if (values.first() !in shown) add("${values.first().text.orEmpty()}: missing")
        if (hidden > 0 && "+$hidden" !in texts) add("does not say that $hidden values are hidden")
        if (shown.size > 1 && names.any { it.size != 1 }) add("the names of ${shown.map { it.text }} are $names")
    }
}

private fun StatValue.isNamedBy(text: String): Boolean =
    if (text.endsWith(ELLIPSIS)) name.orEmpty().startsWith(text.removeSuffix(ELLIPSIS)) else text == name

private fun TextView.problems(root: View): List<String> {
    val lines = (0 until layout.lineCount).map { layout.getLineStart(it) to layout.getLineEnd(it) }
    val isEnded = (0 until layout.lineCount).any { layout.getEllipsisCount(it) > 0 }
    val isWordSplit =
        lines.dropLast(1).any { (_, end) -> text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit() }
    return buildList {
        if (layout.height > height || !isInside(root)) add("$text: no space")
        if (isEnded && text.toString() !in CAN_END) add("$text: ends with an ellipsis")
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
