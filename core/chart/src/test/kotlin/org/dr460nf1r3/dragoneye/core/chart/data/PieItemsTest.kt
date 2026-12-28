package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.WatchedList
import org.dr460nf1r3.dragoneye.core.chart.panel.inLegend
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The slices of a pie chart. Some cases are ported from public/app/plugins/panel/piechart/PieChartPanel.test.tsx of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class PieItemsTest {
    private val browsers = arrayOf("Firefox" to 40.0, "Chrome" to 60.0, "Safari" to 20.0)

    @Test
    fun `the slices have the order of the dashboard`() {
        assertEquals(listOf("Chrome", "Firefox", "Safari"), itemsOf(*browsers).names())
        assertEquals(listOf("Safari", "Firefox", "Chrome"), itemsOf(*browsers, order = Order.ASCENDING).names())
        assertEquals(listOf("Firefox", "Chrome", "Safari"), itemsOf(*browsers, order = Order.NONE).names())
    }

    @Test
    fun `a value that is not a number is the last one in each order`() {
        Order.entries.forEach { order ->
            val items = itemsOf("a" to Double.NaN, "b" to 1.0, "c" to null, "d" to -1.0, order = order)

            assertEquals(order.name, setOf("b", "d"), items.names().take(2).toSet())
            assertEquals(listOf(null, null), items.takeLast(2).map { it.share })
        }
    }

    @Test
    fun `each calculated value has a slice, because the limit is only for rows`() {
        val items = itemsOf(*Array(40) { "s$it" to 1.0 })

        assertEquals(List(40) { "3%" }, items.map { it.percent() })
        assertEquals(1.0, items.sumOf { it.share ?: 0.0 }, 1e-9)
        assertEquals(40, itemsOf(*Array(40) { "s$it" to 1.0 }, limit = 5).size)
    }

    @Test
    fun `the rows of a field have the limit of the panel, or the one of Grafana`() {
        val fields = fieldsOf(seriesOf("a", List(40) { 1.0 }))

        val sizes =
            listOf(null, 0, 30).map { limit ->
                pieOf(fields, PieChartContent(reduceWith(isShowingAllValues = true, limit = limit))).items.size
            }

        assertEquals(listOf(25, 25, 30), sizes)
    }

    @Test
    fun `a slice starts where the one before it ends`() {
        val items = itemsOf("a" to 60.0, "b" to 30.0, "c" to 10.0)

        assertEquals(listOf(0.6, 0.3, 0.1), items.map { it.share })
        assertEquals(listOf(0.0, 0.6, 0.9), items.map { it.start })
    }

    @Test
    fun `a text has the name, the value and the percent`() {
        val items = itemsOf("Chrome" to 60.0, "Firefox" to 40.0)

        assertEquals(
            listOf(listOf("Chrome", "60", "60%"), listOf("Firefox", "40", "40%")),
            items.map { it.texts(setOf(Part.PERCENT, Part.VALUE, Part.NAME)) },
        )
        assertEquals(listOf("60%"), items.first().texts(setOf(Part.PERCENT)))
    }

    @Test
    fun `the percent has the decimals of the field`() {
        val values = arrayOf("a" to 1.0, "b" to 2.0)

        assertEquals("33%", itemsOf(*values).last().texts(setOf(Part.PERCENT)).single())
        assertEquals("33.33%", itemsOf(*values, options = FieldOptions(decimals = 2)).last().percent())
    }

    @Test
    fun `a value below zero has no slice and does not change the others`() {
        val items = itemsOf("in" to 12.0, "out" to -3.0, "rest" to 4.0)

        assertEquals(listOf("in" to 0.75, "rest" to 0.25, "out" to null), items.map { it.value.name to it.share })
        assertEquals(listOf(false, false, true), items.map { it.isBelowZero })
        assertEquals(listOf("75%", "25%", "\u2013"), items.map { it.percent() })
    }

    @Test
    fun `without a value above zero there is no slice`() {
        assertEquals(listOf(null, null), itemsOf("a" to 0.0, "b" to 0.0).map { it.share })
        assertEquals("none", itemsOf("a" to 0.0, options = FieldOptions(noValue = "none")).single().percent())
    }

    @Test
    fun `a hidden field is not a part of the whole`() {
        val hidden = FieldRules.Override(Matcher.ByName("Chrome"), FieldOptions(visibility = FieldVisibility(true)))
        val items = itemsOf(*browsers, overrides = listOf(hidden))

        assertEquals(listOf("Firefox", "Safari"), items.names())
        assertEquals(1.0, items.sumOf { it.share ?: 0.0 }, 1e-9)
    }

    @Test
    fun `the legend leaves out a field that it does not show, and has a limit`() {
        val visibility = FieldVisibility(isHiddenInLegend = true)
        val hidden = FieldRules.Override(Matcher.ByName("Chrome"), FieldOptions(visibility = visibility))
        val items = itemsOf(*browsers, overrides = listOf(hidden))
        val content = PieChartContent(reduceWith())

        assertEquals(listOf("Firefox", "Safari"), items.inLegend(content).names())
        val limited = content.copy(legend = PieChartContent.Legend(limit = 1))
        assertEquals(listOf("Firefox"), items.inLegend(limited).names())
    }

    @Test
    fun `two values with one name are different`() {
        val keys = itemsOf("a" to 1.0, "a" to 2.0, "b" to 3.0).map { it.key }

        assertEquals(3, keys.toSet().size)
    }

    @Test
    fun `the largest result reads each value only some times`() {
        var reads = 0
        val values = WatchedList(size = 200_000, onRead = { reads++ }) { it % 977.0 }
        val content = PieChartContent(reduceWith(isShowingAllValues = true, limit = 200_000))
        val fields = fieldsOf(tableOf("a" to Column.Numbers(values)), panel = panelOf(content))

        assertEquals(1000, pieOf(fields, content).items.size)
        assertTrue("$reads reads", reads <= 2 * values.size)
    }

    private fun List<PieItem>.names() = map { it.value.name }

    private fun PieItem.percent() = texts(setOf(Part.PERCENT)).single()

    private fun itemsOf(
        vararg values: Pair<String, Double?>,
        order: Order = Order.DESCENDING,
        options: FieldOptions = FieldOptions(),
        overrides: List<FieldRules.Override> = emptyList(),
        limit: Int? = null,
    ): List<PieItem> {
        val content = PieChartContent(reduceWith(limit = limit), order = order)
        val frames = values.map { (name, value) -> seriesOf(name, listOf(value)) }
        val fields = fieldsOf(*frames.toTypedArray(), panel = panelOf(content, options, overrides))
        return pieOf(fields, content).items
    }
}
