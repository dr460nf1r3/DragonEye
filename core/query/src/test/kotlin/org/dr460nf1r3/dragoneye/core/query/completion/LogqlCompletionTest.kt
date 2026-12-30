package org.dr460nf1r3.dragoneye.core.query.completion

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.logql.QueryResult
import org.dr460nf1r3.dragoneye.core.logs.logql.resultOf
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** The `^` is the cursor. */
class LogqlCompletionTest {
    private val logs =
        FakeLogSource().apply {
            val labels = mapOf("app" to "web", "job" to """a "b"\c""", "k8s.pod" to "x")
            stored += LogLine(time = Instant.ofEpochSecond(1), text = "", stream = LogStream(labels))
        }
    private val completion = LogqlCompletion(logs)

    @Test
    fun `an empty query has the history and the functions without a request`() =
        runTest {
            val entries = complete("^").entries

            assertEquals(List(10) { "query_$it" }, entries.take(10).map { it.label })
            assertEquals(LogqlWords.functions, entries.drop(10))
            assertEquals(listOf("rate", "rate_counter"), complete("sum(rat^e)").entries.map { it.label }.take(2))
            assertEquals(emptyList<String>(), logs.labelRequests)
        }

    @Test
    fun `the grammar knows each function`() {
        val names = LogqlWords.functions.map { it.label }
        val calls =
            mapOf(
                "quantile_over_time" to """(0.9, {a="b"} | unwrap c [5m])""",
                "label_replace" to """(vector(1), "a", "b", "c", "d")""",
                "vector" to "(1)",
            )

        val unknown =
            names.filterNot { name ->
                val aggregated =
                    listOf("(vector(1))", "(5, vector(1))", """({a="b"}[5m])""", """({a="b"} | unwrap c [5m])""")
                (calls[name]?.let(::listOf) ?: aggregated).any { resultOf(name + it) == QueryResult.NUMBERS }
            }

        assertEquals(emptyList<String>(), unknown)
    }

    @Test
    fun `a function for a range starts with a selector`() =
        runTest {
            completion.assertEdit("sum(rate(ap^))", entry = "app", expected = "sum(rate({app=^}))")
            assertEquals("names(loki, all)", logs.labelRequests.single())
        }

    /** LogQL has no quotes for the name of a label, so `k8s.pod` cannot be in a selector. */
    @Test
    fun `offers the labels that the selector does not have`() =
        runTest {
            val list = complete("""rate({app="web", ^}[5m])""")

            assertEquals(listOf("job"), list.entries.map { it.label })
            assertEquals("""names(loki, {app="web"})""", logs.labelRequests.single())
            assertTrue(list.entries.single().isOpen)
            completion.assertEdit("{jo^b}", entry = "job", expected = "{job=^}")
        }

    @Test
    fun `a label of an aggregation has no operator`() =
        runTest {
            completion.assertEdit(
                marked = """sum by (jo^) (rate({app="web"}[5m]))""",
                entry = "job",
                expected = """sum by (job^) (rate({app="web"}[5m]))""",
            )
            assertEquals("""names(loki, {app="web"})""", logs.labelRequests.first())
        }

    @Test
    fun `offers the values of a label`() =
        runTest {
            val value = """a "b"\c"""
            completion
                .assertEdit("""{app="web", job=^}""", entry = value, expected = """{app="web", job="a \"b\"\\c"^}""")
            assertEquals("""values(job, loki, {app="web"})""", logs.labelRequests.first())
            completion.assertEdit("""{job="a^x"}""", entry = value, expected = """{job="a \"b\"\\c"^}""")
            completion.assertEdit("{app=`w^x`}", entry = "web", expected = """{app="web"^}""")
        }

    @Test
    fun `offers the stages behind a selector`() =
        runTest {
            completion.assertEdit("""{app="web"} ^""", entry = "|=", expected = """{app="web"} |= "^"""")
            completion.assertEdit("""{app="web"} |^""", entry = "| json", expected = """{app="web"} | json^""")
            completion.assertEdit("""{app="web"} | js^""", entry = "json", expected = """{app="web"} | json^""")
            completion.assertEdit(
                marked = """rate({app="web"} ^)""",
                entry = "[\$__auto]",
                expected = $$"""rate({app="web"} [$__auto]^)""",
            )
            assertEquals(emptyList<String>(), logs.labelRequests)
        }

    @Test
    fun `only a query with a range can calculate with a label`() =
        runTest {
            assertEquals(listOf("unpack"), complete("""{app="web"} | un^""").entries.map { it.label })
            completion
                .assertEdit(
                    """rate({app="web"} | un^)""",
                    entry = "unwrap",
                    expected = """rate({app="web"} | unwrap^)""",
                )
        }

    @Test
    fun `the durations are the ones of Loki`() =
        runTest {
            val labels = complete("rate({app=\"web\"}[^])").entries.map { it.label }

            assertEquals("\$__auto", labels.first())
            assertTrue("\$__rate_interval" !in labels)
        }

    @Test
    fun `the source of a link is stronger than the one of the profile`() =
        runTest {
            complete("{^}", source = "other")

            assertEquals("names(other, all)", logs.labelRequests.single())
        }

    @Test
    fun `an error of Loki is in the list`() =
        runTest {
            logs.failure = StackError.SignedOut

            assertEquals(StackError.SignedOut, complete("{^}").error)
            assertEquals(null, complete("sum(rat^)").error)
        }

    private suspend fun complete(
        marked: String,
        source: String? = null,
    ) = completion.complete(SAMPLE_PROFILE.copy(lokiUid = "loki"), requestAt(marked).copy(source = source))
}
