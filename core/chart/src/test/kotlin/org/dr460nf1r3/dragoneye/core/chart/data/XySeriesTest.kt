package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Mapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Series
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from public/app/plugins/panel/xychart/utils.test.ts and
 * public/app/plugins/panel/xychart/XYChartTooltip.test.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
class XySeriesTest {
    private val both = Series(frame = 0, x = Matcher.ByName("x"), y = Matcher.ByName("y"))

    @Test
    fun `each field with numbers after the first one is a series`() {
        assertEquals(emptyList<XySeries>(), seriesOf())
        assertEquals(listOf("x" to "y1", "x" to "y2"), seriesOf(rows("x", "y1", "y2")).map { it.x.name to it.y.name })
        assertEquals(emptyList<XySeries>(), seriesOf(rows("x")))
        assertEquals(emptyList<XySeries>(), seriesOf(frameOf(timesOf(2))))
    }

    @Test
    fun `the fields for the colour and the size are not series of an automatic chart`() {
        val options = Series(color = Matcher.ByName("noise"), size = Matcher.ByName("people"))
        val series = seriesOf(rows("x", "y", "noise", "people"), options = listOf(options)).single()

        assertEquals(listOf("y", "noise", "people"), listOf(series.y, series.color, series.size).map { it?.name })
    }

    @Test
    fun `an entry of a manual chart is one series, also of a field that it uses again`() {
        val again = both.copy(y = Matcher.ByName("size"), size = Matcher.ByName("size"))
        val any = both.copy(y = Matcher.ByType(ColumnType.NUMBER))
        val data = rows("x", "y", "size")

        assertEquals("size", seriesOf(data, options = listOf(again), mapping = Mapping.MANUAL).single().y.name)
        assertEquals("y", seriesOf(data, options = listOf(any), mapping = Mapping.MANUAL).single().y.name)
        assertEquals(2, seriesOf(data, options = listOf(any)).size)
    }

    @Test
    fun `an entry finds its frame by the place in the result`() {
        val frames = arrayOf(rows("x", "y"), rows("x", "y"), rows("load", "heat"))

        val second = seriesOf(*frames, options = listOf(both.copy(frame = 1)), mapping = Mapping.MANUAL).single()
        assertEquals(frames[1].fields[1], second.y.field)
        assertEquals(3, seriesOf(*frames).size)
        assertEquals(0, seriesOf(*frames, options = listOf(both.copy(frame = 2)), mapping = Mapping.MANUAL).size)
    }

    @Test
    fun `only a matcher makes a time the horizontal axis`() {
        val data = frameOf(timesOf(2), *rows("load", "heat").fields.toTypedArray())
        val byTime = Series(x = Matcher.ByName("Time"))

        assertEquals("load", seriesOf(data).single().x.name)
        assertEquals(listOf("load", "heat"), seriesOf(data, options = listOf(byTime)).map { it.y.name })
        assertEquals("Time", seriesOf(data, options = listOf(byTime)).first().x.name)
    }

    @Test(timeout = 10_000)
    fun `an expression that the app refused finds no field`() {
        val slow = "/(x+x+)+y/"
        val data = rows("x".repeat(100), "y")
        val refused = dataOf(data).copy(refusedRegexes = listOf(RefusedRegex(slow, isSlow = true)))
        val options = Series(y = Matcher.ByRegexp(slow), color = Matcher.ByRegexp(slow))

        assertEquals(
            emptyList<XySeries>(),
            xySeriesOf(
                panelFields(panelOf(), refused, ENGLISH_UTC),
                XyChartContent(SAMPLE_LEGEND, series = listOf(options)),
            ),
        )
    }

    @Test
    fun `a hidden field is not a series`() {
        val hidden = FieldOptions(visibility = FieldVisibility(isHidden = true))

        assertEquals(listOf("y2"), seriesOf(rows("x", "y1", "y2"), overrides = mapOf("y1" to hidden)).map { it.name })
    }

    @Test
    fun `the palette gives its colours only to the series that need one`() {
        val fixed = FieldOptions(color = FieldColor(mode = "fixed", fixed = "red"))
        val series = seriesOf(rows("x", "a", "b", "c"), overrides = mapOf("b" to fixed))
        val byField = seriesOf(rows("x", "y", "noise"), options = listOf(Series(color = Matcher.ByName("noise"))))

        assertEquals(
            listOf(ChartColor.Slot(0), ChartColor.Slot(1)),
            series.map { it.ownColor }.filter { it is ChartColor.Slot },
        )
        assertEquals(true, series[1].ownColor is ChartColor.Hue)
        assertEquals("noise", byField.single().color?.name)
    }

    @Test
    fun `the names of the series say only their difference`() {
        assertEquals(listOf("cpu", "mem"), seriesOf(rows("x", "server cpu", "server mem")).map { it.name })
        assertEquals(
            "Room",
            seriesOf(rows("x", "y"), options = listOf(both.copy(name = "Room")), mapping = Mapping.MANUAL)
                .single()
                .name,
        )
    }

    @Test
    fun `a point has the values of its axes, its size, its colour and then all others`() {
        val host = columnOf("host", Column.Texts(listOf("serverA", "serverB")))
        val data = frameOf(host, *rows("x", "y", "noise", "people").fields.toTypedArray())
        val options = Series(color = Matcher.ByName("noise"), size = Matcher.ByName("people"))
        val hidden = FieldOptions(visibility = FieldVisibility(isHiddenInTooltip = true))

        val series = seriesOf(data, options = listOf(options)).single()
        assertEquals(listOf("host"), series.rest.map { it.name })
        assertEquals(
            listOf("x" to "2", "y" to "20", "people" to "40", "noise" to "30", "host" to "serverB"),
            series.shownValues(1),
        )
        val shown = seriesOf(data, options = listOf(options), overrides = mapOf("y" to hidden, "host" to hidden))
        assertEquals(listOf("x", "people", "noise"), shown.single().shownValues(0).map { it.first })
    }

    @Test
    fun `a field with two uses has its value one time`() {
        val options = both.copy(size = Matcher.ByName("y"), color = Matcher.ByName("x"))
        val series = seriesOf(rows("x", "y"), options = listOf(options), mapping = Mapping.MANUAL).single()

        assertEquals(listOf("x" to "1", "y" to "10"), series.shownValues(0))
    }

    @Test
    fun `a value has the name of its field without the name of the series`() {
        val series = seriesOf(rows("x", "cpu usage", "cpu")).associateBy { it.y.name }

        assertEquals(
            "usage",
            series
                .getValue("cpu usage")
                .copy(name = "cpu")
                .shownValues(0)[1]
                .first,
        )
        assertEquals("cpu", series.getValue("cpu").shownValues(0)[1].first)
    }

    // The first field has 1 and 2, and each other one ten times the number of its place.
    private fun rows(vararg names: String): Frame {
        val columns =
            names.mapIndexed { index, name ->
                val values = if (index == 0) listOf(1.0, 2.0) else listOf(index * 10.0, index * 10.0 + 10)
                columnOf(name, Numbers(values))
            }
        return frameOf(*columns.toTypedArray())
    }

    private fun seriesOf(
        vararg frames: Frame,
        options: List<Series> = listOf(Series()),
        mapping: Mapping = Mapping.AUTO,
        overrides: Map<String, FieldOptions> = emptyMap(),
    ): List<XySeries> {
        val content = XyChartContent(NO_LEGEND, mapping, options)
        val rules = overrides.map { (name, change) -> FieldRules.Override(Matcher.ByName(name), change) }
        return xySeriesOf(fieldsOf(*frames, panel = panelOf(content, overrides = rules)), content)
    }
}

private fun XySeries.shownValues(row: Int): List<Pair<String, String>> =
    shownFields().map { (name, field) -> name to field.shownAt(row).text }
