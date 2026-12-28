package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EACH_PANEL
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SERVER_EXPRESSION_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.logFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

private const val SECRET = "a line of the user"
private val LINES = logFrame(SECRET to 1)
private val NUMBERS = result(1.0).frames.single()
private val LOKI = target("{job=\"node\"}").copy(loki = LokiOptions(maxLines = 40))
private val BY_MESSAGE = LOKI.copy(expression = "sum by (msg) (rate({job=\"node\"} | json [5m]))")

/** A log line and a trace are data of the user, so the specification forbids to store one, whatever panel shows it. */
@RunWith(Parameterized::class)
class SnapshotConfidentialTest(
    type: String,
) {
    private val content = CONTENTS.getValue(type)

    @Test
    fun `never keeps a line of a Loki query`() = assertNotKept(listOf(LOKI, target("up").copy(refId = "B")), LINES)

    /** An expression has its own name, and the query of its lines is hidden. */
    @Test
    fun `never keeps a line that comes out of an expression`() =
        assertNotKept(listOf(LOKI, target("SELECT * FROM A").copy(refId = "B")), LINES.copy(refId = "B"))

    /** The user cannot list the data sources, and the dashboard names the wrong type. */
    @Test
    fun `never keeps a line of a data source with a wrong type`() = assertNotKept(listOf(target("{job=\"x\"}")), LINES)

    /** The answer of such a source has no mark. The app does not know the last type, or nothing gives a type. */
    @Test
    fun `keeps only the answers of data sources that return metrics`() {
        val others =
            listOf("tempo", "elasticsearch", "victoriametrics-logs-datasource", "mysql", "a-later-plugin", null)
        others.forEach { type -> assertNotKept(listOf(target("up").copy(sourceType = type)), NUMBERS) }
    }

    /** The server gets all queries of the panel for an expression, also the hidden ones. */
    @Test
    fun `never keeps what an expression makes of another source`() {
        val spans = target("").copy(sourceType = "tempo")
        val count = target("count(A)").copy(refId = "B", sourceUid = SERVER_EXPRESSION_SOURCE, sourceType = "__expr__")
        assertNotKept(listOf(spans, count), NUMBERS)
    }

    @Test
    fun `keeps what an expression makes of a metric`() =
        runTest {
            val sum = target("\$A * 2").copy(refId = "B", sourceUid = SERVER_EXPRESSION_SOURCE, sourceType = null)
            val kept = savedWith(EngineBench(this), listOf(target("up"), sum), result(1.0)).panels[PanelKey("lines")]

            assertEquals(result(1.0).takeUnless { content is PanelContent.Logs }, kept?.data)
        }

    @Test
    fun `never keeps a label that a query makes from a line`() = assertNotKept(listOf(BY_MESSAGE), NUMBERS)

    /** The dashboard only has the name of the variable, so the value decides. */
    @Test
    fun `never keeps a label of a stage that is the value of a variable`() =
        assertNotKept(listOf(LOKI.copy(expression = "sum by (msg) (rate({job=\"node\"} \$stages [5m]))")), NUMBERS)

    @Test
    fun `keeps the numbers of a metric query, but no panel for lines`() =
        runTest {
            val metric = LOKI.copy(expression = $$"""sum(rate({job="node"} |= "error" [$__auto]))""")
            val kept = savedWith(EngineBench(this), listOf(metric), result(1.0)).panels[PanelKey("lines")]?.data

            assertEquals(result(1.0).takeUnless { content is PanelContent.Logs }, kept)
        }

    private fun assertNotKept(
        targets: List<Target>,
        frame: Frame,
    ) = runTest {
        val snapshot = savedWith(EngineBench(this), targets, PanelData(listOf(frame), errors = emptyMap()))

        assertEquals(mapOf(PanelKey("other") to result(1.0)), snapshot.panels.mapValues { it.value.data })
        assertEquals(mapOf(PanelKey("lines") to Omission.CONFIDENTIAL), snapshot.omitted)
        assertFalse(SECRET in KEPT_DASHBOARD.encode(snapshot))
    }

    private suspend fun savedWith(
        bench: EngineBench,
        targets: List<Target>,
        answer: PanelData,
    ): DashboardSnapshot {
        bench.panels.answer = { request ->
            Outcome.Success(if (request.targets == listOf(OTHER)) result(1.0) else answer)
        }
        val lines = panel("lines").copy(targets = targets, content = content)
        val other = panel("other").copy(targets = listOf(OTHER))
        val resolved = bench.resolve(dashboard(rowOf(lines, other), variables = listOf(STAGES), isStarred = true))

        val shown = bench.viewer.panels(viewOf(resolved, "lines", "other")).last()

        assertTrue("The screen shows the answer", "$answer" in "${shown.getValue(PanelKey("lines"))}")
        bench.writer.flush()
        return checkNotNull(bench.snapshot())
    }

    companion object {
        private val OTHER = target("other")
        private val STAGES =
            Variable.Textbox(name = "stages", label = null, isHidden = false, saved = chosen("| json"))

        private val CONTENTS = EACH_PANEL.map { it.content }.associateBy { it.javaClass.simpleName }

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun types(): Set<String> = CONTENTS.keys
    }
}
