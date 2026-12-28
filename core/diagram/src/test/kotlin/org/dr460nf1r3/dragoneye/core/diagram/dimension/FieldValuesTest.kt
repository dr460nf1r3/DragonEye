package org.dr460nf1r3.dragoneye.core.diagram.dimension

import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.shownFrames
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale

/**
 * Ported from public/app/features/dimensions/color.test.ts, public/app/features/dimensions/scale.test.ts,
 * public/app/features/dimensions/scalar.test.ts, public/app/features/dimensions/text.test.ts and
 * public/app/features/dimensions/utils.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class FieldValuesTest {
    @Test
    fun `finds a field by its name or by the name that the dashboard shows`() {
        val values =
            valuesOf(fieldOf("a", 1), fieldOf("b", Column.Numbers(listOf(2.0)), FieldOptions(displayName = "B")))

        assertEquals("a", values.nameOf("a"))
        assertEquals("b", values.nameOf("B"))
        assertNull(values.find("c"))
        assertNull(values.find(null))
        assertNull(values.find(""))
    }

    @Test
    fun `the first frame that has the field counts`() {
        val values =
            valuesOf(
                Frame(refId = "A", name = "a", fields = listOf(fieldOf("x", 1))),
                Frame(refId = "B", name = "b", fields = listOf(fieldOf("y", 2))),
            )

        assertEquals("2", values.textOf(Dimension.Text(fixed = "", field = "y")))
    }

    @Test
    fun `a size supports negative values`() {
        val numbers = listOf(-20.0, -10.0, -5.0, 0.0, 5.0, 10.0, 20.0)
        val field = fieldOf("hello", Column.Numbers(numbers), FieldOptions(min = -10.0, max = 10.0))

        val scale = scaleOf(Dimension.Scale(fixed = 0f, min = -1f, max = 1f, field = "hello"), field)

        assertEquals(listOf(-1f, -1f, -0.5f, 0f, 0.5f, 1f, 1f), numbers.indices.map(scale::sizeAt))
    }

    @Test
    fun `a size without its field is the fixed one`() {
        assertEquals(
            4f,
            scaleOf(Dimension.Scale(fixed = 4f, min = 0f, max = 1f, field = "missing"), fieldOf("a", 1)).last,
        )
    }

    @Test
    fun `a field with equal values has the smallest size`() {
        val scale = scaleOf(Dimension.Scale(fixed = 0f, min = 2f, max = 10f, field = "flat"), fieldOf("flat", 5, 5))

        assertEquals(listOf(2f, 2f), listOf(scale.sizeAt(0), scale.sizeAt(1)))
    }

    @Test
    fun `the last value that exists gives the size`() {
        val field = fieldOf("v", 10, 20, null)

        val scale = scaleOf(Dimension.Scale(fixed = 0f, min = 0f, max = 100f, field = "v"), field)

        assertEquals(100f, scale.last)
        assertEquals(listOf(0f, 100f, 0f), List(3) { scale.sizeAt(it) })
    }

    @Test
    fun `an angle starts again or stops at its limit`() {
        val field = valuesOf(fieldOf("v", 370, -370, null)).find("v")
        val angle = Dimension.Angle(min = -360f, max = 360f, field = "v")

        assertEquals(listOf(10f, -10f, 0f), List(3) { angle.angleAt(it, field) })
        assertEquals(listOf(360f, -360f, 0f), List(3) { angle.copy(isClamped = true).angleAt(it, field) })
        assertEquals(30f, Dimension.Angle(fixed = 30f).angleAt(0, null))
    }

    @Test
    fun `a text has the unit of its field`() {
        val values =
            valuesOf(fieldOf("level", Column.Numbers(listOf(70.0, 72.0, null)), FieldOptions(unit = "percent")))

        assertEquals("72%", values.textOf(Dimension.Text(fixed = "", field = "level")))
        assertEquals("Tank", values.textOf(Dimension.Text("Tank")))
    }

    @Test
    fun `a text without the name of its field has the first field with texts`() {
        val values = valuesOf(fieldOf("num", 1, 2), fieldOf("str", listOf("a", "b")))

        assertEquals("b", values.textOf(Dimension.Text(fixed = "", field = "")))
        assertEquals("fallback", values.textOf(Dimension.Text(fixed = "fallback", field = "missing")))
    }

    @Test
    fun `a colour is the one of the value, the one of the field, or the fixed one`() {
        val steps = listOf(Thresholds.Step(null, "green"), Thresholds.Step(50.0, "red"))
        val byValue =
            FieldOptions(
                color = FieldColor(mode = "thresholds", fixed = null),
                thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, steps),
            )
        val fixed = FieldOptions(color = FieldColor(mode = "fixed", fixed = "blue"))
        val values =
            valuesOf(
                fieldOf("level", Column.Numbers(listOf(10.0, 72.0)), byValue),
                fieldOf("other", Column.Numbers(listOf(1.0)), fixed),
            )

        assertEquals(values.find("level")?.colorAt(1), values.colorOf(Dimension.Color("grey", field = "level")))
        assertEquals(MarkColor.named("blue"), values.colorOf(Dimension.Color("grey", field = "other")))
        assertEquals(MarkColor.named("red"), values.colorOf(Dimension.Color("red", field = "missing")))
    }

    @Test
    fun `a transparent colour is no colour`() {
        val colors = listOf("transparent", "rgba(255, 0, 0, 0)", "#ff000000", "#0000")

        assertEquals(List(4) { null }, colors.map { valuesOf(fieldOf("a", 1)).colorOf(Dimension.Color(it)) })
        assertEquals(MarkColor.named("#ff0000"), valuesOf(fieldOf("a", 1)).colorOf(Dimension.Color("#ff0000ff")))
    }

    private fun FieldValues.nameOf(shown: String) = find(shown)?.run { field.name }

    private fun scaleOf(
        source: Dimension.Scale,
        field: Field,
    ) = valuesOf(field).scaleOf(source)

    private fun valuesOf(vararg fields: Field) = valuesOf(Frame(refId = "A", name = "", fields = fields.asList()))

    private fun valuesOf(vararg frames: Frame) =
        FieldValues(
            shownFrames(
                panel = panelOf(CanvasContent()),
                data = dataOf(*frames),
                locale = Locale.US,
                zone = ZoneOffset.UTC,
            ),
        )
}
