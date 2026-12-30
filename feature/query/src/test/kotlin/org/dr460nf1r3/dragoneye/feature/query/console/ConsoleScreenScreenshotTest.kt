package org.dr460nf1r3.dragoneye.feature.query.console

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.sin

private val TABLE = ConsoleQuery("""up{job="node"}""")
private val GRAPH =
    ConsoleQuery($$"""rate(node_cpu_seconds_total{mode="user"}[$__rate_interval])""", ConsoleQuery.Mode.GRAPH)
private val ERROR = StackError.QueryFailed("""invalid parameter "query": 1:5: parse error: unclosed left parenthesis""")

private val ENTRIES =
    listOf(
        Completion(
            kind = Completion.Kind.METRIC,
            label = "node_load1",
            insertion = "node_load1",
            detail = "gauge",
            documentation = "1m load average.",
        ),
        Completion(kind = Completion.Kind.METRIC, label = "node_load15", insertion = "node_load15"),
        Completion(
            kind = Completion.Kind.FUNCTION,
            label = "label_replace",
            insertion = "label_replace",
            detail = "label_replace(v instant-vector, dst_label string, replacement string)",
            documentation = "Matches the regular expression against the value of the label.",
        ),
        Completion(kind = Completion.Kind.LABEL_NAME, label = "nodename", insertion = "nodename="),
        Completion(kind = Completion.Kind.LABEL_VALUE, label = "node", insertion = "\"node\""),
        Completion(kind = Completion.Kind.HISTORY, label = "sum by (job) (up)", insertion = "sum by (job) (up)"),
        Completion(kind = Completion.Kind.DURATION, label = "5m", insertion = "5m"),
        Completion(kind = Completion.Kind.KEYWORD, label = "smoothed", insertion = "smoothed"),
    )

private val ROWS_WITH_VALUE_FIRST =
    CONSOLE_TABLE.copy(fields = CONSOLE_TABLE.fields.run { takeLast(1) + drop(1).dropLast(1) + first() })
private val SERIES =
    arrayOf(
        series("web-1:9100") { 0.4 + sin(it / 6.0) / 5 },
        series("web-2:9100") { 0.2 + sin(it / 9.0) / 10 },
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ConsoleScreenScreenshotTest {
    private val empty = open(ConsoleQuery())
    private val completion =
        open(ConsoleQuery("sum(node)")).copy(suggestions = suggestions(ENTRIES, error = null))
    private val table = open(TABLE, result = ConsoleResult(answer(TABLE, ROWS_WITH_VALUE_FIRST)))
    private val graph = open(GRAPH, result = ConsoleResult(answer(GRAPH, *SERIES)))
    private val wrong = open(ConsoleQuery("sum("), result = ConsoleResult(problem = ERROR))
    private val nothing =
        open(
            TABLE,
            result = ConsoleResult(answer(TABLE, ROWS_WITH_VALUE_FIRST).run { copy(data = data.copy(emptyList())) }),
        )

    @Test
    fun empty() = screen("Empty", empty)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun emptyDark() = screen("Empty_dark", empty)

    @Test
    @Config(fontScale = 2f)
    fun emptyLargeFont() = screen("Empty_large_font", empty)

    @Test
    @Config(qualifiers = WIDE)
    fun emptyWide() = screen("Empty_wide", empty)

    @Test
    fun completion() = screen("Completion", completion, cursor = 8)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun completionDark() = screen("Completion_dark", completion, cursor = 8)

    @Test
    @Config(fontScale = 2f)
    fun completionLargeFont() = screen("Completion_large_font", completion, cursor = 8)

    @Test
    @Config(qualifiers = WIDE)
    fun completionWide() = screen("Completion_wide", completion, cursor = 8)

    @Test
    fun completionWithoutStack() {
        val functions = ENTRIES.filter { it.kind == Completion.Kind.FUNCTION }
        screen(
            name = "Completion_without_stack",
            state = completion.copy(suggestions = suggestions(functions, StackError.Unreachable)),
            cursor = 8,
        )
    }

    @Test
    fun table() = screen("Table", table)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun tableDark() = screen("Table_dark", table)

    @Test
    @Config(fontScale = 2f)
    fun tableLargeFont() = screen("Table_large_font", table)

    @Test
    @Config(qualifiers = WIDE)
    fun tableWide() = screen("Table_wide", table)

    @Test
    fun graph() = screen("Graph", graph)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun graphDark() = screen("Graph_dark", graph)

    @Test
    @Config(fontScale = 2f)
    fun graphLargeFont() = screen("Graph_large_font", graph)

    @Test
    @Config(qualifiers = WIDE)
    fun graphWide() = screen("Graph_wide", graph)

    @Test
    fun error() = screen("Error", wrong)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun errorDark() = screen("Error_dark", wrong)

    @Test
    @Config(fontScale = 2f)
    fun errorLargeFont() = screen("Error_large_font", wrong)

    @Test
    @Config(qualifiers = WIDE)
    fun errorWide() = screen("Error_wide", wrong)

    @Test
    fun errorAboveResult() =
        screen(
            "Error_above_result",
            wrong.copy(result = ConsoleResult(answer(TABLE, ROWS_WITH_VALUE_FIRST), problem = ERROR)),
        )

    @Test
    fun noResult() = screen("No_result", nothing)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun noResultDark() = screen("No_result_dark", nothing)

    @Test
    @Config(fontScale = 2f)
    fun noResultLargeFont() = screen("No_result_large_font", nothing)

    @Test
    @Config(qualifiers = WIDE)
    fun noResultWide() = screen("No_result_wide", nothing)
}
