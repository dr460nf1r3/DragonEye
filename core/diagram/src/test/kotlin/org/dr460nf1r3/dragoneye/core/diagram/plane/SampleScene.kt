package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/** A square of 40 units in each corner of a plane with 400 units. */
internal class SampleScene(
    override val start: PlaneStart? = null,
    override val scales: PlaneScales = PlaneScales(largestFit = 2f, largest = 8f),
) : DiagramScene {
    override val bounds = Rect(left = 0f, top = 0f, right = 400f, bottom = 400f)
    override val items =
        listOf("North west" to Offset.Zero, "South east" to Offset(x = 360f, y = 360f)).map { (name, corner) ->
            PlaneItem(
                id = name,
                title = name,
                facts = listOf(PlaneFact(name = "Requests", value = "12 /s")),
                area = PlaneArea.Box(Rect(offset = corner, size = Size(width = 40f, height = 40f))),
            )
        }
    override val byId = items.associateBy(PlaneItem::id)

    override fun DrawScope.draw(
        place: PlanePlace,
        selected: String?,
        pen: PlanePen,
    ) {
        items.forEach { item ->
            val rect = (item.area as PlaneArea.Box).rect
            val corner = place.toScreen(rect.topLeft)
            val end = place.toScreen(rect.bottomRight)
            drawRect(
                if (item.id == selected) Color.Red else Color.Gray,
                topLeft = corner,
                size = Rect(topLeft = corner, bottomRight = end).size,
            )
        }
    }
}
