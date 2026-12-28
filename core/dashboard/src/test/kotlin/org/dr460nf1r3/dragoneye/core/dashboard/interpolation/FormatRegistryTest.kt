package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * [FormatVariableValueTest] has the cases that Grafana itself also has. The ones here are ported from
 * `packages/scenes/src/variables/interpolation/formatRegistry.test.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
class FormatRegistryTest {
    @Test
    fun `formats one value`() {
        assertEquals("foo\\ bar", format("lucene", value = "foo bar"))
        assertEquals("-1", format("lucene", value = "-1"))
        assertEquals("\\-test", format("lucene", value = "-test"))
        assertEquals("'test\\\"value'", format("sqlstring", value = "test\"value"))
        assertEquals("var-server=helloAZ%25%3D", format("queryparam", value = "helloAZ%="))
        assertEquals(
            "/any-path/any-second-path?query=foo%28%29bar%20BAZ",
            format("uriencode", value = "/any-path/any-second-path?query=foo()bar BAZ"),
        )
    }

    @Test
    fun `formats a list`() {
        assertEquals("__empty__", formatList("lucene"))
        assertEquals("""("foo\ bar" OR "baz")""", formatList("lucene", "foo bar", "baz"))
        assertEquals("{AA,BB,C.*}", formatList("glob", "AA", "BB", "C.*"))
        assertEquals("test\\.", formatList("regex", "test."))
        assertEquals(
            "'test','test''value2','test\\\"value3'",
            formatList("sqlstring", "test", "test'value2", "test\"value3"),
        )
        assertEquals("hello | world", formatList("join: | ", "hello", "world"))
    }

    @Test
    fun `formats a list for an address with other names`() {
        val values = arrayOf("mysql&postgres", "databases!")

        assertEquals("server=api&server=database", formatList("customqueryparam", "api", "database"))
        assertEquals("p-server=api", formatList("customqueryparam:p-server", "api"))
        assertEquals(
            "p-server=v-mysql%26postgres&p-server=v-databases%21",
            formatList("customqueryparam:p-server:v-", *values),
        )
        assertEquals(
            "space%20%26%20ampersand%21=v%26%20mysql%26postgres&space%20%26%20ampersand%21=v%26%20databases%21",
            formatList("customqueryparam:space & ampersand!:v& ", *values),
        )
    }

    @Test
    fun `formats a number as a date`() {
        val expected =
            mapOf(
                "date" to "2020-07-13T20:19:09.254Z",
                "date:iso" to "2020-07-13T20:19:09.254Z",
                "date:seconds" to "1594671549",
                "date:ms" to "1594671549254",
                "date:YYYY-MM" to "2020-07",
                "date:YYYY-MM:ss" to "2020-07:09",
                "date:YYYY:MM:DD" to "2020:07:13",
            )

        assertEquals(expected, expected.mapValues { (format, _) -> format(format, "1594671549254") })
        assertEquals("NaN", format("date", value = "tomorrow"))
        assertEquals("22:19", formatted(single("1594671549254"), "date:HH:mm", ZoneId.of("Europe/Berlin")))
    }

    private fun single(value: String) = ReferencedValue.single("server", value)

    private fun format(
        format: String,
        value: String,
    ) = formatted(single(value), format, ZoneOffset.UTC)

    private fun formatList(
        format: String,
        vararg values: String,
    ) = formatted(
        ReferencedValue("server", values.map { VariableOption(it, it) }, isList = true),
        format,
        ZoneOffset.UTC,
    )
}
