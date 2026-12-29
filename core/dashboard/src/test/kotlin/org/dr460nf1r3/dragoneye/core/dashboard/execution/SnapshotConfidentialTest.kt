package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.EACH_PANEL
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SERVER_EXPRESSION_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.SHARED_PANEL_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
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
private val SPANS =
    Frame(
        refId = "A",
        name = null,
        fields = listOf(texts(name = "spanID", text = "a1"), texts(name = "tags", text = """[{"value": "$SECRET"}]""")),
    )
private val NUMBERS = result(1.0).frames.single()
private val LOKI = target("{job=\"node\"}").copy(loki = LokiOptions(maxLines = 40))
private val BY_MESSAGE = LOKI.copy(expression = "sum by (msg) (rate({job=\"node\"} | json [5m]))")

/**
 * A log line and a span are data of the user, and the specification forbids to store one, no matter which panel shows
 * it.
 */
@RunWith(Parameterized::class)
class SnapshotConfidentialTest(
    type: String,
) {
    private val content = CONTENTS.getValue(type)
    private val isConfidential = content is PanelContent.Logs || content is LogsTableContent || content is TracesContent

    // The rows of a dashboard list do not come from a query.
    private val DashboardSnapshot.answers get() = panels.filterValues { it.data.items == null }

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
            val kept = savedWith(EngineBench(this), listOf(target("up"), sum), result(1.0)).answers[PanelKey("lines")]

            assertEquals(result(1.0).takeIf { content.hasResult && !isConfidential }, kept?.data)
        }

    @Test
    fun `never keeps a label that a query makes from a line`() = assertNotKept(listOf(BY_MESSAGE), NUMBERS)

    /** The dashboard only has the name of the variable, so the value decides. */
    @Test
    fun `never keeps a label of a stage that is the value of a variable`() =
        assertNotKept(listOf(LOKI.copy(expression = "sum by (msg) (rate({job=\"node\"} \$stages [5m]))")), NUMBERS)

    /** Only Loki has a column of its own, and an Elasticsearch data source is not a Loki one. */
    @Test
    fun `never keeps a line of another data source that names its frames`() =
        assertNotKept(listOf(target("")), withoutColumns(LINES).copy(type = Frame.Type.LOG_LINES))

    /** A span has the parameters and the headers of a request. */
    @Test
    fun `never keeps a tag of a span`() = assertNotKept(listOf(target("0af7651916cd43dd")), SPANS)

    /** The columns have other names after a server expression, but the data source gives the type. */
    @Test
    fun `never keeps a span of a data source that names its frames`() =
        assertNotKept(listOf(target("0af7651916cd43dd")), withoutColumns(LINES).copy(type = Frame.Type.SPANS))

    @Test
    fun `never keeps what a transformation makes out of a line`() =
        assertNotKept(listOf(target("{job=\"x\"}")), LINES, transformations = listOf(HIDES_COLUMNS))

    @Test
    fun `never keeps a line that another panel gives`() =
        runTest { assertEquals(emptySet<PanelKey>(), keptOfCopy(EngineBench(this), LOKI, LINES)) }

    /** The app does not know what the source is, only that the panel is for lines or spans. */
    @Test
    fun `keeps no panel for lines or spans that shows the numbers of another panel`() =
        runTest {
            val copy = listOf(PanelKey("copy")).takeIf { content.hasResult && !isConfidential }

            assertEquals(
                setOf(PanelKey("source")) + copy.orEmpty(),
                keptOfCopy(EngineBench(this), target("up"), NUMBERS),
            )
        }

    @Test
    fun `keeps the numbers of a metric query, but no panel for lines or spans`() =
        runTest {
            val metric = LOKI.copy(expression = $$"""sum(rate({job="node"} |= "error" [$__auto]))""")
            val kept = savedWith(EngineBench(this), listOf(metric), result(1.0)).answers[PanelKey("lines")]?.data

            assertEquals(result(1.0).takeIf { content.hasResult && !isConfidential }, kept)
        }

    private suspend fun keptOfCopy(
        bench: EngineBench,
        query: Target,
        frame: Frame,
    ): Set<PanelKey> {
        bench.panels.answer = { Outcome.Success(PanelData(listOf(frame), errors = emptyMap())) }
        val source = panel("source").copy(targets = listOf(query))
        val copy = panel("copy").copy(targets = listOf(SHOWS_SOURCE), content = content)
        val resolved = bench.resolve(dashboard(rowOf(source, copy), isStarred = true))

        bench.viewer.panels(viewOf(resolved, "copy")).last()

        bench.writer.flush()
        return bench.snapshot()?.run { answers.keys }.orEmpty()
    }

    private fun assertNotKept(
        targets: List<Target>,
        frame: Frame,
        transformations: List<Transformation> = emptyList(),
    ) = runTest {
        val answer = PanelData(listOf(frame), errors = emptyMap())
        val snapshot =
            savedWith(
                bench = EngineBench(this),
                targets = targets,
                answer = answer,
                transformations = transformations,
            )

        assertEquals(mapOf(PanelKey("other") to result(1.0)), snapshot.answers.mapValues { it.value.data })
        val omitted = mapOf(PanelKey("lines") to Omission.CONFIDENTIAL).takeIf { content.hasResult }
        assertEquals(omitted.orEmpty(), snapshot.omitted)
        assertFalse(SECRET in KEPT_DASHBOARD.encode(snapshot))
    }

    private suspend fun savedWith(
        bench: EngineBench,
        targets: List<Target>,
        answer: PanelData,
        transformations: List<Transformation> = emptyList(),
    ): DashboardSnapshot {
        bench.panels.answer = { request ->
            Outcome.Success(if (request.targets == listOf(OTHER)) result(1.0) else answer)
        }
        bench.transformer.answer = { data -> Outcome.Success(data.copy(frames = data.frames.map(::withoutColumns))) }
        val lines = panel("lines").copy(targets = targets, content = content, transformations = transformations)
        val other = panel("other").copy(targets = listOf(OTHER))
        val resolved = bench.resolve(dashboard(rowOf(lines, other), variables = listOf(STAGES), isStarred = true))

        val shown = bench.viewer.panels(viewOf(resolved, "lines", "other")).last()

        if (transformations.isEmpty() && content.hasResult) {
            assertTrue("The screen shows the answer", "$answer" in "${shown.getValue(PanelKey("lines"))}")
        }
        bench.writer.flush()
        return checkNotNull(bench.snapshot())
    }

    private fun withoutColumns(frame: Frame) =
        frame.copy(fields = frame.fields.filter { it.column is Column.Texts }.take(1))

    companion object {
        private val HIDES_COLUMNS = Transformation(id = "organize", options = JsonObject(emptyMap()), filter = null)
        private val SHOWS_SOURCE =
            target("").copy(
                sourceUid = SHARED_PANEL_SOURCE,
                shared = SharedPanel(id = "source", hasTransformations = false),
            )
        private val OTHER = target("other")
        private val STAGES =
            Variable.Textbox(name = "stages", label = null, isHidden = false, saved = chosen("| json"))

        private val CONTENTS = EACH_PANEL.map { it.content }.associateBy { it.javaClass.simpleName }

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun types(): Set<String> = CONTENTS.keys
    }
}

private fun texts(
    name: String,
    text: String,
) = Field(name = name, labels = emptyMap(), displayName = null, column = Column.Texts(listOf(text)))
