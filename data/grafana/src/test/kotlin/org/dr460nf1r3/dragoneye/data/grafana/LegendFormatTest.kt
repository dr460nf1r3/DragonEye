package org.dr460nf1r3.dragoneye.data.grafana

import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from `packages/grafana-data/src/utils/legend.test.ts` of Grafana 13.4.0 (Apache-2.0). */
class LegendFormatTest {
    private val labels = mapOf("a" to "AAA", "b" to "BBB", "with space" to "CCC")

    @Test
    fun `works without any labels`() {
        assertEquals("hello", renderLegendFormat("hello", emptyMap()))
        assertEquals("hello", renderLegendFormat("hello", labels))
    }

    @Test
    fun `Simple replace`() {
        assertEquals("value: AAA", renderLegendFormat("value: {{a}}", labels))
        assertEquals("AAA CCC", renderLegendFormat("{{a}} {{with space}}", labels))
        assertEquals("AAA", renderLegendFormat("{{ a }}", labels))
    }

    @Test
    fun `Bad syntax`() {
        assertEquals("value: {{a}", renderLegendFormat("value: {{a}", labels))
        assertEquals("value: {a}}}", renderLegendFormat("value: {a}}}", labels))
        assertEquals("value: {a}", renderLegendFormat("value: {{{a}}}", labels))
    }
}
