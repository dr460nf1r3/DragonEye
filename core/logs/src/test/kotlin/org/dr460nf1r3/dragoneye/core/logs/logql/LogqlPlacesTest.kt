package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

/** The `^` is the cursor. */
class LogqlPlacesTest {
    private val app = LabelMatcher(name = "app", value = "web")
    private val pod = LabelMatcher(name = "pod", value = "w.+", LabelMatcher.Operation.MATCHES)

    @Test
    fun `a calculation starts in an empty text, in a bracket and behind an operator`() {
        assertPlace(LogqlPlace.Empty, "^", " ^ ")
        assertPlace(
            LogqlPlace.Calculation,
            "su^",
            "sum(^)",
            "sum(ra^te({app=\"web\"}[5m]))",
            "sum by (app) (^)",
            "topk(5, ^)",
            "(^)",
            "label_replace(^)",
            "rate({app=\"web\"}[5m]) / ^",
            "rate({app=\"web\"}[5m]) / su^",
        )
    }

    @Test
    fun `a function for a range needs a selector`() =
        assertPlace(LogqlPlace.Stream, "rate(^)", "sum(count_over_time(^", "quantile_over_time(0.99, ^)", "rate(jo^)")

    @Test
    fun `the name of a label has the other matchers of its selector`() {
        assertPlace(LogqlPlace.LabelNames(emptyList()), "{^}", "{", "sum(rate({jo^}[5m]))", "{j^ob}")
        assertPlace(
            LogqlPlace.LabelNames(listOf(app)),
            """{app="web",^}""",
            """{app="web", jo^}""",
            """rate({^, app="web"}[5m])""",
            """sum(rate({jo^, app="web"}[5m])) + sum(rate({app="other"}[5m]))""",
        )
        assertPlace(LogqlPlace.LabelNames(listOf(app, pod)), """{app="web", ^, pod=~"w.+"}""")
    }

    @Test
    fun `the value of a label has the place of its string`() {
        assertPlace(LogqlPlace.LabelValues("job", emptyList(), literal = null), "{job=^}", "{job=no^", "{job!~^}")
        assertPlace(LogqlPlace.LabelValues("job", emptyList(), literal = 5..6), """{job="^"}""")
        assertPlace(LogqlPlace.LabelValues("job", listOf(app), literal = 5..10), """{job="no^de", app="web"}""")
        assertPlace(LogqlPlace.LabelValues("job", listOf(app), literal = 16..19), """{app="web", job="no\^"""")
        assertPlace(LogqlPlace.LabelValues("job", emptyList(), literal = 5..8), "{job=`n^o`}")
    }

    @Test
    fun `a grouping has the matchers of the lines that it counts, on both sides of them`() {
        assertPlace(LogqlPlace.Grouping(listOf(app)), """sum by (^) (rate({app="web"}[5m]))""")
        assertPlace(LogqlPlace.Grouping(listOf(app)), """sum(rate({app="web"}[5m])) without (pod, jo^)""")
        assertPlace(LogqlPlace.Grouping(emptyList()), "sum by (^")
    }

    @Test
    fun `behind a selector there is a stage, and a range only in a function`() {
        assertPlace(LogqlPlace.AfterStage(start = 13, isInFunction = false), """{app="web"}  ^""")
        assertPlace(LogqlPlace.AfterStage(start = 17, isInFunction = true), """rate({app="web"} ^)""")
        assertPlace(LogqlPlace.AfterStage(start = 17, isInFunction = true), """rate({app="web"} |^)""")
        assertPlace(LogqlPlace.AfterStage(start = 24, isInFunction = true), """rate({app="web"} | json ^)""")
        assertPlace(LogqlPlace.AfterStage(start = 24, isInFunction = true), """rate({app="web"} |= "|" ^)""")
        assertPlace(LogqlPlace.AfterPipe(isInFunction = false), """{app="web"} | ^""", """{app="web"} |js^""")
        assertPlace(LogqlPlace.AfterPipe(isInFunction = true), """rate({app="web"} | json | un^)""")
    }

    @Test
    fun `the range has the durations`() =
        assertPlace(LogqlPlace.Range, "rate({app=\"web\"}[^])", "rate({app=\"web\"}[\$__a^])", "rate({} | json [5^m])")

    @Test
    fun `nothing fits in a text, in a comment and behind a complete part`() =
        assertPlace(
            null,
            """{app="web"^}""",
            """{app="web" ^}""",
            """{app ^}""",
            """{app="web"}^""",
            """{app="web"} |= "{jo^"""",
            """{app="web"} | level="err^"""",
            """{app="web"} | level=^""",
            """{app="web"} # don't {^""",
            """rate({app="web"}[5m] ^)""",
            """sum(rate({app="web"}[5m]) ^)""",
            """sum by (app ^)""",
            """sum(rate({app="web"}[5m])) ^""",
            """label_replace(vector(1), ^)""",
        )

    private fun assertPlace(
        expected: LogqlPlace?,
        vararg marked: String,
    ) = marked.forEach { text ->
        val query = text.replace(oldValue = "^", newValue = "")
        assertEquals(text, expected, placeIn(query, text.indexOf('^').takeIf { it >= 0 } ?: text.length))
    }
}
