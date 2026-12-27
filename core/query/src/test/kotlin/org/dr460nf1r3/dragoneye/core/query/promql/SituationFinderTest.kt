package org.dr460nf1r3.dragoneye.core.query.promql

import org.dr460nf1r3.dragoneye.core.query.promql.RangeModifier.ANCHORED
import org.dr460nf1r3.dragoneye.core.query.promql.RangeModifier.SMOOTHED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * The `^` is the cursor. The original writes no metric name as a missing key, and here it is null.
 *
 * Ported from
 * `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.test.ts` of the
 * Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
class SituationFinderTest {
    private val matcher = Regex("""([^=!]+)(=~|!~|!=|=)(.*)""")
    private val four = labels("one=val1", "two!=val2", "three=~val3", "four!~val4")

    @Test
    fun `offers both range modifiers for functions that extrapolate`() {
        listOf("rate", "increase", "delta").forEach { name ->
            listOf("[5m] ^", "[5m] smoo^", "[\$__rate_interval] ^").forEach { end ->
                assertSituation("$name(requests_total$end)", Situation.AfterSelector(listOf(ANCHORED, SMOOTHED)))
            }
        }
    }

    @Test
    fun `offers only anchored for functions that count`() {
        listOf("changes", "resets").forEach { name ->
            assertSituation("$name(requests_total[5m] ^)", Situation.AfterSelector(listOf(ANCHORED)))
        }
    }

    @Test
    fun `offers smoothed for an instant selector`() {
        assertSituation("temperature{job=\"api\"} ^", Situation.AfterSelector(listOf(SMOOTHED)))
    }

    @Test
    fun `does not offer range modifiers in other places`() {
        listOf(
            "irate(requests_total[5m] ^)",
            "rate(requests_total[5m:] ^)",
            "rate(requests_total[5m] smoothed ^)",
            "rate(requests_total{job=\"foo ^\"}[5m])",
        ).forEach { assertFalse(it, situation(it) is Situation.AfterSelector) }
    }

    @Test
    fun `finds the places outside of braces`() {
        assertSituation("^", Situation.Empty)
        assertSituation("sum(one) / ^", Situation.AtRoot)
        assertSituation("sum(^)", Situation.InFunction)
        assertSituation("sum(one) / sum(^)", Situation.InFunction)
        assertSituation("something{}[^]", Situation.InDuration)
        assertSituation("something{label~^}", expected = null)
    }

    @Test
    fun `finds the place for a label name`() {
        assertSituation("something{^}", Situation.LabelNames("something", emptyList()))
        assertSituation("sum(something) by (^)", Situation.Grouping("something"))
        assertSituation("sum by (^) (something)", Situation.Grouping("something"))
        assertSituation(
            """something{one="val1",two!="val2",three=~"val3",four!~"val4",^}""",
            Situation.LabelNames("something", four),
        )
        assertSituation("{^}", Situation.LabelNames(metric = null, emptyList()))
        assertSituation("""{one="val1",^}""", Situation.LabelNames(metric = null, labels("one=val1")))
    }

    /** Not in the original, whose editor asks before the first letter. */
    @Test
    fun `finds the place for a label name that is half written`() {
        listOf("up{jo^}", "up{^jo}", "up{ jo^ }", "up{jo^").forEach {
            assertSituation(it, Situation.LabelNames("up", emptyList()))
        }
        assertSituation("{jo^}", Situation.LabelNames(metric = null, emptyList()))
        assertSituation("""up{one="val1", jo^}""", Situation.LabelNames("up", labels("one=val1")))
        assertSituation("""up{jo^, one="val1"}""", Situation.LabelNames("up", labels("one=val1")))
        assertSituation("""up{one="val1" jo^}""", expected = null)
        assertSituation("""up{jo^="val1"}""", expected = null)
    }

    @Test
    fun `reads the values of the other labels`() {
        assertSituation("""{one='val\'1',^}""", Situation.LabelNames(metric = null, labels("one=val'1")))
        assertSituation("""{one="val\"1",^}""", Situation.LabelNames(metric = null, labels("one=val\"1")))
        assertSituation("""{one=`val\"1`,^}""", Situation.LabelNames(metric = null, labels("one=val\\\"1")))
    }

    @Test
    fun `finds the place for a label name after a metric in quotes`() {
        assertSituation("""{"metric.name"^}""", expected = null)
        assertSituation("""{"metric.name", ^}""", Situation.LabelNames("metric.name", emptyList()))
        assertSituation("""{"metric.name", "^"}""", Situation.LabelNames("metric.name", emptyList(), isQuoted = true))
        assertSituation(
            """{"metric.name", label1="val", ^}""",
            Situation.LabelNames("metric.name", labels("label1=val")),
        )
        assertSituation("""sum by (^)(rate({"metric.name", label1="val"}[1m]))""", Situation.Grouping("metric.name"))
    }

    @Test
    fun `finds the place for a label value after a metric in quotes`() {
        assertSituation("""{"metric.name", label1="^"}""", quotedValue("label1"))
        assertSituation("""{"metric.name", "utf8.label"="^"}""", quotedValue("\"utf8.label\""))
        assertSituation(
            """{"metric.name", label1="val", "utf8.label"="^"}""",
            quotedValue("\"utf8.label\"", "label1=val"),
        )
        assertSituation(
            """{"metric.name", "utf8.label"="val",  label1="^"}""",
            quotedValue("label1", "\"utf8.label\"=val"),
        )
    }

    @Test
    fun `a label with a colon is not valid`() {
        listOf(
            """metric{"label": "^"}""",
            """metric{"label with space": "^"}""",
            """metric{"label_🤖": "^"}""",
            """metric{"Spaß": "^"}""",
            """{"metric", "Spaß": "^"}""",
        ).forEach { assertSituation(it, expected = null) }
    }

    @Test
    fun `finds the place for a value of a label in quotes`() {
        assertSituation("""something{"job"=^}""", value("\"job\""))
        assertSituation("""something{"job📈"=^}""", value("\"job📈\""))
        assertSituation("""something{"job with space"=^,host="h1"}""", value("\"job with space\"", "host=h1"))
    }

    @Test
    fun `finds the place for a label value`() {
        listOf("=", "!=", "=~", "!~").forEach { assertSituation("something{job$it^}", value("job")) }
        assertSituation("""something{job=^,host="h1"}""", value("job", "host=h1"))
        assertSituation("""something{job="j1",host="^"}""", value("host", "job=j1").copy(isQuoted = true))
        assertSituation("""{job=^,host="h1"}""", value("job", "host=h1").copy(metric = null))
        assertSituation(
            """something{one="val1",two!="val2",three=^,four=~"val4",five!~"val5"}""",
            value("three", "one=val1", "two!=val2", "four=~val4", "five!~val5"),
        )
    }

    @Test
    fun `a place after a value needs a comma`() {
        listOf("""something{job="j1"^}""", """something{job="j1" ^ }""", """something{job="j1" ^   ,   }""")
            .forEach { assertSituation(it, expected = null) }
    }

    @Test
    fun `finds all labels when the cursor is between them`() {
        assertSituation(
            """{one="val1", ^,two!="val2",three=~"val3",four!~"val4"}""",
            Situation.LabelNames(metric = null, four),
        )
    }

    private fun value(
        label: String,
        vararg others: String,
    ) = Situation.LabelValues(metric = "something", label = label, others = labels(*others), isQuoted = false)

    private fun quotedValue(
        label: String,
        vararg others: String,
    ) = Situation.LabelValues(metric = "metric.name", label = label, others = labels(*others), isQuoted = true)

    private fun labels(vararg texts: String) =
        texts.map { text ->
            val (name, operator, value) = checkNotNull(matcher.matchEntire(text)) { text }.destructured
            Label(name = name, value = value, operator = operator)
        }

    private fun assertSituation(
        marked: String,
        expected: Situation?,
    ) = assertEquals(marked, expected, situation(marked))

    private fun situation(marked: String): Situation? =
        SituationFinder.find(marked.replace(oldValue = "^", newValue = ""), marked.indexOf('^'))
}
