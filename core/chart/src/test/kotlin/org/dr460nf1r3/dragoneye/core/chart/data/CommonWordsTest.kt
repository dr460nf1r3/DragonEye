package org.dr460nf1r3.dragoneye.core.chart.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The first test is ported from public/app/plugins/panel/xychart/utils.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class CommonWordsTest {
    @Test
    fun `finds the words that all names have`() {
        assertEquals("cpu idle", commonWordsOf(listOf("cpu idle A", "cpu idle B")))
        assertEquals("", commonWordsOf(listOf("cpu", "cpu")))
        assertEquals("", commonWordsOf(listOf("foo", "bar")))
    }

    @Test
    fun `finds the words at both ends of names with a different length`() {
        assertEquals("node load", commonWordsOf(listOf("node a load", "node b c load", "node d load")))
        assertEquals(listOf("a", "b c", "d"), withoutCommonWords(listOf("node a load", "node b c load", "node d load")))
    }

    @Test
    fun `a name keeps its words if it has no others`() {
        assertEquals(listOf("cpu", "cpu idle"), withoutCommonWords(listOf("cpu", "cpu idle")))
        assertEquals(listOf("a load", "a load"), withoutCommonWords(listOf("a load", "a load")))
        assertEquals(listOf("node load"), withoutCommonWords(listOf("node load")))
        assertEquals(emptyList<String>(), withoutCommonWords(emptyList()))
    }
}
