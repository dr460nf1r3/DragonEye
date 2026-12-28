package org.dr460nf1r3.dragoneye.core.diagram.icon

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

private const val MOST_CHARACTERS = 100_000
private const val SIDES = 4
private val VIEW_BOX = Regex("""[ \t\r\n]viewBox[ \t\r\n]*=[ \t\r\n]*["']([^"']*)["']""")
private val PATH = Regex("""<path(?=[ \t\r\n])[^>]*?[ \t\r\n]d[ \t\r\n]*=[ \t\r\n]*["']([^"']*)["']""")
private val SEPARATOR = Regex("""[ \t\r\n,]+""")

/** The shape of an icon of Grafana. It has no colour of its own. */
@Immutable
internal class SvgIcon(
    val path: Path,
    val box: Rect,
) {
    /** Fills the [area] in pixels as far as the proportions of the icon permit it. */
    fun DrawScope.drawIcon(
        area: Rect,
        color: Color,
    ) {
        val factor = minOf(a = area.width / box.width, b = area.height / box.height)
        withTransform({
            translate(left = area.center.x, top = area.center.y)
            scale(scaleX = factor, scaleY = factor, pivot = Offset.Zero)
            translate(left = -box.center.x, top = -box.center.y)
        }) { drawPath(path, color) }
    }
}

/** Only reads what the icons of Grafana have: a `viewBox` and paths. Null for any other file. */
internal fun svgIconOf(text: String): SvgIcon? {
    val source = text.takeIf { it.length <= MOST_CHARACTERS }.orEmpty()
    val box = VIEW_BOX.find(source)?.let { boxOf(it.groupValues[1]) }
    val lines = PATH.findAll(source).joinToString(" ") { it.groupValues[1] }
    return if (box == null || box.isEmpty || lines.isBlank()) null else pathOf(lines)?.let { SvgIcon(it, box) }
}

private fun boxOf(text: String): Rect? {
    val sides = text.trim().split(SEPARATOR).mapNotNull(String::toFloatOrNull)
    if (sides.size != SIDES) return null
    val (x, y, width, height) = sides
    return Rect(left = x, top = y, right = x + width, bottom = y + height)
}

private fun pathOf(lines: String): Path? =
    try {
        PathParser().parsePathString(lines).toPath()
    } catch (_: IllegalArgumentException) {
        null
    }
