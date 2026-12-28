package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Override
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SLOW = "/(x+x+)+y/"

class RefusedRegexTest {
    private val plain = panel("a")
    private val nothing = plain.fields.defaults

    @Test
    fun `names the expression of an override that the app cannot read`() {
        val refused = refusedIn(matcher = Matcher.AnyOf(listOf(Matcher.ByRegexp("/(/"), Matcher.ByRegexp("/a/"))))

        assertEquals(listOf(RefusedRegex("/(/", isSlow = false)), refused)
    }

    @Test(timeout = 10_000)
    fun `names an expression that takes too long for a name or a value`() {
        val slow = listOf(RefusedRegex(SLOW, isSlow = true))

        assertEquals(slow, refusedIn(matcher = Matcher.ByRegexp(SLOW), name = "x".repeat(100)))
        assertEquals(slow, refusedIn(mapping = SLOW, text = "x".repeat(100)))
        assertEquals(emptyList<RefusedRegex>(), refusedIn(mapping = SLOW, text = "xxy"))
    }

    private fun refusedIn(
        matcher: Matcher = Matcher.First,
        mapping: String = "/a/",
        name: String = "Value",
        text: String = "b",
    ): List<RefusedRegex> {
        var data: PanelData? = null
        runTest {
            val bench = EngineBench(this)
            val field =
                result(1.0)
                    .frames
                    .single()
                    .fields
                    .single()
            val answer =
                result(1.0).run {
                    copy(
                        frames =
                            frames.map {
                                it.copy(fields = listOf(field.copy(name = name, column = Column.Texts(listOf(text)))))
                            },
                    )
                }
            bench.panels.answer = { Outcome.Success(answer) }
            val mapped =
                nothing.copy(mappings = listOf(ValueMapping.Pattern(mapping, ValueMapping.Display("found", null))))
            val fields = plain.fields.copy(overrides = listOf(Override(matcher, mapped)))
            val resolved = bench.resolve(dashboard(rowOf(plain.copy(fields = fields))))
            val states = bench.viewer.panels(viewOf(resolved, "a")).last()
            data = (states.getValue(PanelKey("a")) as PanelState.Ready).data
        }
        return checkNotNull(data).refusedRegexes
    }
}
