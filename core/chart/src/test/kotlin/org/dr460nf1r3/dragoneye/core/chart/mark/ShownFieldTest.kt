package org.dr460nf1r3.dragoneye.core.chart.mark

import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode.ABSOLUTE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale

private val BY_VALUE = FieldColor("thresholds", null)

class ShownFieldTest {
    private val ShownField.colors get() = scale.map { it.color }

    @Test
    fun `a value has the text and the colour that the dashboard gives it`() {
        val steps = listOf(Thresholds.Step(null, "green"), Thresholds.Step(80.0, "red"))
        val load = fieldWith(FieldOptions(unit = "percent", thresholds = Thresholds(ABSOLUTE, steps), color = BY_VALUE))

        assertEquals(listOf("40%", "90%", ""), List(3, load::textAt))
        assertNotEquals(load.colorAt(0), load.colorAt(1))
        assertEquals("load", load.name)
    }

    @Test
    fun `a value without a meaning has the colour of its field`() {
        val load = fieldWith(FieldOptions(color = FieldColor(mode = "fixed", fixed = "blue")))

        assertEquals(MarkColor.named("dark-blue"), load.colorAt(0))
        assertEquals(MarkColor.named("dark-blue"), load.ownColor)
    }

    @Test
    fun `the scale has the ranges of the thresholds, or the lowest and the highest value`() {
        val steps = listOf(Thresholds.Step(null, "green"), Thresholds.Step(80.0, "red"))
        val thresholds = FieldOptions(thresholds = Thresholds(ABSOLUTE, steps), color = BY_VALUE)
        val ramp = FieldOptions(unit = "percent", color = FieldColor(mode = "continuous-GrYlRd", fixed = null))

        assertEquals(
            listOf("< 80", "80+"),
            fieldWith(thresholds).scale.map { it.name },
        )
        assertEquals(fieldWith(thresholds).run { listOf(colorAt(0), colorAt(1)) }, fieldWith(thresholds).colors)
        assertEquals(listOf("40%", "90%"), fieldWith(ramp).scale.map { it.name })
        assertEquals(fieldWith(ramp).run { listOf(colorAt(0), colorAt(1)) }, fieldWith(ramp).colors)
    }

    @Test
    fun `a calculated number has the unit of the field`() {
        assertEquals("1.50 KiB", fieldWith(FieldOptions(unit = "bytes")).textOf(1_536.0))
    }

    @Test
    fun `a field with one colour has no scale`() {
        val single = Thresholds(ABSOLUTE, listOf(Thresholds.Step(null, "green")))

        assertEquals(
            emptyList<MarkName>(),
            fieldWith(FieldOptions(color = FieldColor(mode = "fixed", fixed = "blue"))).scale,
        )
        assertEquals(emptyList<MarkName>(), fieldWith(FieldOptions(thresholds = single, color = BY_VALUE)).scale)
    }

    @Test
    fun `a grey and an unknown colour are neutral`() {
        assertEquals(MarkColor.Neutral, MarkColor.named("#D9D9D9"))
        assertEquals(MarkColor.Neutral, MarkColor.named("text"))
        assertNotEquals(MarkColor.Neutral, MarkColor.named("#73BF69"))
    }

    private fun fieldWith(options: FieldOptions): ShownField {
        val frame = Frame("A", null, listOf(columnOf("load", Column.Numbers(listOf(40.0, 90.0, null)))))
        return shownFrames(
            panel = panelOf(options = options),
            data = dataOf(frame),
            locale = Locale.US,
            zone = ZoneOffset.UTC,
        ).single()
            .fields
            .single()
    }
}
