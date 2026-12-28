package org.dr460nf1r3.dragoneye.core.logs.line

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val MEGABYTE = 1_000_000
private const val SECOND = 1_000L
private const val SMALL_STACK = 256L * 1024

class LineFieldsTest {
    @Test
    fun `the values of a JSON object are its fields, in their order`() {
        assertFields(
            """ {"msg":"disk \"a\" full","level":"error","free":1.50,"ok":false,"by":null,"":"x"} """,
            "msg" to "disk \"a\" full",
            "level" to "error",
            "free" to "1.50",
            "ok" to "false",
            "by" to "null",
            "" to "x",
        )
    }

    @Test
    fun `a nested object gives one field for each value, and an array stays together`() {
        assertFields(
            """{"http":{"request":{"method":"GET"},"codes":[200,{"a":"b"}]},"none":{},"list":[]}""",
            "http.request.method" to "GET",
            "http.codes" to """[200,{"a":"b"}]""",
            "none" to "{}",
            "list" to "[]",
        )
    }

    @Test
    fun `an object below a very long path stays together`() {
        val name = "n".repeat(200)

        assertFields("""{"$name":{"a":1,"b":2}}""", name to """{"a":1,"b":2}""")
    }

    @Test
    fun `JSON without an object has no fields`() {
        listOf("""["a","b"]""", "42", "\"text\"", "null").forEach { assertFields(it) }
    }

    @Test
    fun `a line that only looks like JSON has no JSON fields`() {
        listOf("{", "{}", "{oops}", """{"a":1""", """{"a":1} tail""", """{"a" 1}""", "{{ template }}").forEach {
            assertFields(it)
        }
        assertFields("{level=info} msg=hello", "msg" to "hello")
    }

    @Test
    fun `a pair of logfmt is a field`() {
        assertFields(
            """ts=2026-12-27T14:30:00Z level=info  msg="a b" url=/x?a=b size= app.kubernetes.io/name=web""",
            "ts" to "2026-12-27T14:30:00Z",
            "level" to "info",
            "msg" to "a b",
            "url" to "/x?a=b",
            "size" to "",
            "app.kubernetes.io/name" to "web",
        )
    }

    @Test
    fun `a quoted value of logfmt has its escaped characters`() {
        assertFields(
            """msg="say \"hi\" \\ a\tb\nc" next="" path="C:\dir" html="\u003cb\u00" end=1""",
            "msg" to """say "hi" \ a""" + "\tb\nc",
            "next" to "",
            "path" to """C:\dir""",
            "html" to "<b\\u00",
            "end" to "1",
        )
    }

    @Test
    fun `a sign is not a part of a character number`() {
        assertFields("""a="\u+041" b="\u-041"""", "a" to "\\u+041", "b" to "\\u-041")
    }

    @Test
    fun `a quote without an end does not hide the next pairs`() {
        assertFields("""msg="not closed level=warn code=\"""", "msg" to "\"not", "level" to "warn", "code" to "\\\"")
    }

    @Test
    fun `words, addresses and comparisons between the pairs are not fields`() {
        assertFields("""GET /x?a=b "c=d" ==e 5=6 a== host=db1""", "a" to "=", "host" to "db1")
        assertFields("connection refused")
        assertFields("")
    }

    @Test
    fun `a pair can occur two times`() {
        assertFields("a=1 a=2", "a" to "1", "a" to "2")
        assertFields("a=1\nb=2", "a" to "1", "b" to "2")
    }

    @Test
    fun `a line with a hundred levels has fields, and one with more has none`() {
        val deepest = "[".repeat(98) + "{}" + "]".repeat(98)

        assertFields("""{"a":$deepest}""", "a" to deepest)
        assertFields("""{"a":[$deepest]}""")
    }

    @Test(timeout = 5 * SECOND)
    fun `deep nesting does not stop the app`() {
        val objects = "{\"a\":".repeat(20_000) + "1" + "}".repeat(20_000)
        val arrays = "{\"a\":" + "[".repeat(50_000) + "]".repeat(50_000) + "}"

        assertFields(objects)
        assertFields(arrays)
    }

    /** A thread of the app has a small stack, and a line can have any depth between a flat one and a refused one. */
    @Test(timeout = 60 * SECOND)
    fun `no depth of nesting fills the stack of a thread`() {
        val shapes = listOf("{\"a\":" to "}", "[" to "]", "[{\"a\":" to "}]")
        val depths = generateSequence(50) { it * 3 / 2 }.takeWhile { it < 50_000 }

        depths.forEach { depth ->
            shapes.forEach { (open, close) ->
                val line = """{"a":${open.repeat(depth)}1${close.repeat(depth)},"b":2}"""
                assertNull("$open with the depth $depth", failureOnSmallStack { fieldsOf(line) })
            }
        }
    }

    private fun failureOnSmallStack(work: () -> Unit): Throwable? {
        var failure: Throwable? = null
        val thread = Thread(null, work, "small stack", SMALL_STACK)
        thread.setUncaughtExceptionHandler { _, problem -> failure = problem }
        thread.start()
        thread.join()
        return failure
    }

    @Test
    fun `brackets in a text are not nesting`() {
        val text = """\"[{""".repeat(1_000)

        assertFields("""{"a":"$text"}""", "a" to "\"[{".repeat(1_000))
    }

    @Test(timeout = 5 * SECOND)
    fun `a line of a megabyte has no fields and is not read`() {
        listOf("""{"a":"${"x".repeat(MEGABYTE)}"}""", "a=1 ".repeat(MEGABYTE / 4), "a=\"".repeat(MEGABYTE / 3))
            .forEach { assertFields(it) }
    }

    @Test(timeout = 20 * SECOND)
    fun `the longest line that is read does not take long`() {
        val size = LONGEST_LINE_WITH_FIELDS
        val lines =
            listOf("a=\"", """a=\" """)
                .plus(listOf("""a="\""", "a", "\"", "=", "{", """{"a":""", "[", " ", "a=1 ", """{"a":{"b":["""))
                .map { it.repeat(size / it.length) }

        lines.forEach { fieldsOf(it) }

        assertEquals(size / 4, fieldsOf("a=1 ".repeat(size / 4)).size)
    }

    @Test
    fun `no input throws`() {
        val random = Random(seed = 7)
        val parts = listOf("{", "}", "[", "]", "\"", "\\", ":", ",", "=", " ", "a", "1", "\\u12", "\\ud83d", "\n", "é")

        val lines = List(20_000) { List(random.nextInt(until = 14)) { parts.random(random) }.joinToString("") }

        assertTrue(lines.sumOf { fieldsOf(it).size } > 0)
    }

    private fun assertFields(
        line: String,
        vararg fields: Pair<String, String>,
    ) = assertEquals(line.take(100), fields.map { (name, value) -> LineField(name, value) }, fieldsOf(line))
}
