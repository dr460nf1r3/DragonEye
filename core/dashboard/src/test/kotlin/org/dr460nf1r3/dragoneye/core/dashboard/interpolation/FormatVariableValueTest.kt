package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from public/app/features/templating/formatVariableValue.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class FormatVariableValueTest {
    @Test
    fun `formats a list`() {
        assertEquals("""("test" OR "test2")""", format("lucene", "test", "test2"))
        assertEquals("(test\\.|test2)", format("regex", "test.", "test2"))
        assertEquals("test|test2", format("pipe", "test", "test2"))
        assertEquals("test,build=test2", format("distributed", "test", "test2"))
        assertEquals("test", format("distributed", "test"))
        assertEquals("test,test2", format("csv", "test", "test2"))
        assertEquals("%7Bfoo%28%29bar%20BAZ%2Ctest2%7D", format("percentencode", "foo()bar BAZ", "test2"))
        assertEquals("'test','test\\'2'", format("singlequote", "test", "test'2"))
        assertEquals(""""test","test\"2"""", format("doublequote", "test", "test\"2"))
        assertEquals("'test','test''value2'", format("sqlstring", "test", "test'value2"))
    }

    @Test
    fun `formats one value`() {
        assertEquals("Gi3\\/14", formatSingle(name = "regex", value = "Gi3/14"))
        assertEquals("'test'", formatSingle(name = "singlequote", value = "test"))
        assertEquals("\"test\"", formatSingle(name = "doublequote", value = "test"))
        assertEquals("'test''value'", formatSingle(name = "sqlstring", value = "test'value"))
        assertEquals("'test\n", formatSingle(name = "raw", value = "'test\n"))
        assertEquals("value\\/4", formatSingle(name = "lucene", value = "value/4"))
        assertEquals("a\\\u00a0b\\ c", formatSingle(name = "lucene", value = "a\u00a0b c"))
        assertEquals(
            "&lt;script&gt;alert(asd)&lt;/script&gt;",
            formatSingle(name = "html", value = "<script>alert(asd)</script>"),
        )
    }

    @Test
    fun `escapes each sign that has a meaning in HTML`() {
        assertEquals(
            "&lt;a title=&quot;R&amp;D&#39;s&quot;&gt;",
            formatSingle(name = "html", value = """<a title="R&D's">"""),
        )
        assertEquals("a&amp;b, &quot;c&quot;", format("html", "a&b", "\"c\""))
    }

    @Test
    fun `formats with arguments and for a link`() {
        assertEquals("a;b", format("join:;", "a", "b"))
        assertEquals("a,b", format("join", "a", "b"))
        assertEquals("p-foo=x-A&p-foo=x-B", format("customqueryparam:p-foo:x-", "A", "B"))
        assertEquals("build=A", formatSingle(name = "customqueryparam", value = "A"))
        assertEquals("a%20b/c?d=%28e%29", formatSingle(name = "uriencode", value = "a b/c?d=(e)"))
    }

    private fun formatSingle(
        name: String,
        value: String,
    ): String = format(name, listOf(value), isList = false)

    private fun format(
        name: String,
        vararg values: String,
    ): String = format(name, values.toList(), isList = true)

    private fun format(
        name: String,
        values: List<String>,
        isList: Boolean,
    ): String =
        ValueFormat.format(
            name = name,
            value =
                ReferencedValue(
                    name = "build",
                    options = values.map { VariableOption(text = it, value = it) },
                    isAll = false,
                    isList = isList,
                    isPattern = isList,
                    fixedText = null,
                ),
        )
}
