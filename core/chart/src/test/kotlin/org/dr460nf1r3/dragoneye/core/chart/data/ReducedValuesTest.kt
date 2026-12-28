package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The values that a panel shows. Some cases are ported from packages/grafana-data/src/field/fieldDisplay.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class ReducedValuesTest {
    private val table =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    columnOf("Field 1", Column.Texts(listOf("a", "b", "c"))),
                    columnOf("Field 2", Column.Numbers(listOf(2.0, 4.0, 6.0))),
                ),
        )

    @Test
    fun `each series has one value`() {
        val values =
            valuesOf(
                seriesOf("up", listOf(1.0, 3.0, null)),
                seriesOf("down", listOf(5.0, 7.0)),
                options = reduceWith(),
            )

        assertEquals(listOf("up" to "3", "down" to "7"), values)
    }

    @Test
    fun `the calculation is the one of the dashboard`() {
        assertEquals(
            listOf("a" to "2"),
            valuesOf(seriesOf("a", listOf(1.0, 3.0)), options = reduceWith(Calculation.Standard.MEAN)),
        )
    }

    @Test
    fun `a text has a first and a last value and a count`() {
        val texts =
            seriesOf("a", emptyList()).copy(fields = listOf(columnOf("a", Column.Texts(listOf("x", null, "x", "y")))))
        val expected =
            mapOf(
                Calculation.Standard.FIRST to "x",
                Calculation.Standard.LAST_NOT_NULL to "y",
                Calculation.Standard.COUNT to "3",
                Calculation.Standard.COUNT_ALL to "4",
                Calculation.Standard.DISTINCT_COUNT to "2",
                Calculation.Standard.CHANGE_COUNT to "1",
                Calculation.Standard.MAX to "",
            )

        assertEquals(
            expected,
            expected.mapValues { (calculation, _) ->
                valuesOf(texts, options = reduceWith(calculation, fields = "a")).single().second
            },
        )
    }

    @Test
    fun `leaves out a hidden field`() {
        val panel = statOf(FieldOptions(visibility = FieldVisibility(isHidden = true)))

        assertEquals(emptyList<ReducedValue>(), reducedValues(fieldsOf(table, panel = panel), reduceWith()))
    }

    @Test
    fun `a single value has a name only if the dashboard wants it`() {
        assertEquals(listOf(false, true, true), listOf(1, 0, 2).map { TextMode.AUTO.hasName(it, isNamed = false) })
        assertEquals(true, TextMode.AUTO.hasName(count = 1, isNamed = true))
        assertEquals(
            listOf(TextMode.VALUE_AND_NAME, TextMode.NAME),
            (TextMode.entries - TextMode.AUTO).filter { it.hasName(count = 1, isNamed = false) },
        )
        assertEquals(listOf(TextMode.NAME, TextMode.NONE), TextMode.entries.filterNot { it.hasValue() })
    }

    @Test
    fun `all values have the name of their row`() {
        assertEquals(
            listOf("a" to "2", "b" to "4", "c" to "6"),
            valuesOf(table, options = reduceWith(isShowingAllValues = true)),
        )
        assertEquals(
            listOf("a" to "2", "b" to "4"),
            valuesOf(table, options = reduceWith(isShowingAllValues = true, limit = 2)),
        )
    }

    @Test
    fun `a row with more than one number also has the name of the column`() {
        val wide = table.copy(fields = table.fields + columnOf("Field 3", Column.Numbers(listOf(1.0, 2.0, 3.0))))
        val names = valuesOf(wide, options = reduceWith(isShowingAllValues = true)).map { it.first }

        assertEquals(listOf("a Field 2", "b Field 2", "c Field 2", "a Field 3", "b Field 3", "c Field 3"), names)
    }

    @Test
    fun `the dashboard can choose the fields`() {
        assertEquals(listOf("Field 1" to "c"), valuesOf(table, options = reduceWith(fields = "Field 1")))
        assertEquals(
            listOf("Field 1" to "c", "Field 2" to "6"),
            valuesOf(table, options = reduceWith(fields = "/^Field/")),
        )
    }

    @Test(timeout = 10_000)
    fun `an expression for the fields that cannot be used chooses none`() {
        val long = seriesOf("x".repeat(100), listOf(1.0))

        listOf("/(/", "/(x+x+)+y/").forEach { expression ->
            assertEquals(expression, emptyList<Any>(), valuesOf(long, options = reduceWith(fields = expression)))
        }
    }

    @Test
    fun `shows at most 25 values`() {
        val many = seriesOf("a", List(40) { it.toDouble() })

        assertEquals(25, valuesOf(many, options = reduceWith(isShowingAllValues = true)).size)
    }

    @Test
    fun `a calculation has a value for each series`() {
        val many = Array(40) { seriesOf("s$it", listOf(1.0)) }

        assertEquals(40, valuesOf(*many, options = reduceWith()).size)
        assertEquals(40, valuesOf(*many, options = reduceWith(limit = 2)).size)
    }

    @Test
    fun `a continuous colour mode gives each value its place on the ramp`() {
        val mapping = ValueMapping.Exact("30", ValueMapping.Display(text = null, color = "red"))
        val options =
            FieldOptions(color = FieldColor("continuous-reds", fixed = null), min = 0.0, max = 40.0)
                .copy(mappings = listOf(mapping))
        val values = seriesOf("a", listOf(10.0, 30.0, null))
        val shown = reducedValues(fieldsOf(values, panel = statOf(options)), reduceWith(isShowingAllValues = true))

        assertEquals(
            listOf(
                ChartColor.Ramp(RampStyle.OneHue(0.0), share = 0.25),
                ChartColor.Meaning(Severity.CRITICAL),
                ChartColor.Slot(2),
            ),
            shown.map { it.color },
        )
    }

    @Test
    fun `a value has the colour of its threshold or else its own one`() {
        val thresholds = Thresholds(Mode.ABSOLUTE, listOf(Step(null, "green"), Step(5.0, "red")))
        val frames = arrayOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(7.0)))

        assertEquals(
            listOf(Severity.OK, Severity.CRITICAL).map { ChartColor.Meaning(it) },
            reducedValues(fieldsOf(*frames, panel = statOf(FieldOptions(thresholds = thresholds))), reduceWith())
                .map { it.color },
        )
        assertEquals(
            listOf(ChartColor.Slot(0), ChartColor.Slot(1)),
            reducedValues(fieldsOf(*frames, panel = statOf()), reduceWith()).map { it.color },
        )
    }

    @Test
    fun `a mapping also fits a missing value`() {
        val mapping =
            ValueMapping.Special(ValueMapping.Special.Match.NULL, ValueMapping.Display(text = "gone", color = null))
        val fields =
            fieldsOf(seriesOf("a", listOf(null)), panel = statOf(FieldOptions(mappings = listOf(mapping))))

        assertEquals("gone", reducedValues(fields, reduceWith()).single().display.text)
    }

    private fun valuesOf(
        vararg frames: Frame,
        options: ReduceOptions,
    ): List<Pair<String, String>> =
        reducedValues(fieldsOf(*frames, panel = statOf()), options).map { it.name to it.display.text }

    private fun statOf(options: FieldOptions = FieldOptions()) =
        panelOf(
            content =
                PanelContent.Stat(
                    reduce = reduceWith(),
                    orientation = Orientation.AUTO,
                    textMode = TextMode.AUTO,
                    colorMode = ColorMode.VALUE,
                    hasSparkline = true,
                ),
            options = options,
        )
}
