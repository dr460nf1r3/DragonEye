package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.events.requestOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.variables.jobVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import org.junit.runners.Parameterized.Parameters
import java.lang.reflect.Method
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.Continuation

private typealias Question = suspend EngineBench.(DashboardView) -> Any?

/** A screen asks the engine on the main thread, and a large dashboard must not stop it there. */
@RunWith(Parameterized::class)
internal class CalculationThreadTest(
    private val name: String,
    private val question: Question,
) {
    private val threads = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val readsOfCaller = AtomicInteger()
    private val readsOfEngine = AtomicInteger()

    @After
    fun finish() {
        threads.close()
    }

    @Test
    fun `reads the dashboard on another thread`() =
        runTest {
            val bench = EngineBench(this, threads = CalculationThreads(threads))
            bench.source.answer = { Outcome.Success(listOf("node")) }
            val source = watchedDashboard()
            bench.catalog.dashboards += source
            val resolved = bench.resolve(source)
            val view =
                viewOf(resolved.copy(rows = watched(resolved.rows), variables = watched(resolved.variables)), "1")
            listOf(readsOfCaller, readsOfEngine).forEach { it.set(0) }

            val _ = bench.question(view)

            assertEquals("$name reads on the thread of the caller", 0, readsOfCaller.get())
            assertTrue("$name reads the dashboard", readsOfEngine.get() > 0)
        }

    private fun watchedDashboard() =
        panel("1", expression = "up{job=\"\$job\"}").let { panel ->
            val links = listOf(DataLink(title = "\$job", url = "https://example.org/\$job"))
            dashboard(
                rowOf(panel.copy(targets = watched(panel.targets), links = watched(links))),
                variables = watched(VARIABLES),
            )
        }

    private fun <T> watched(items: List<T>): List<T> {
        val caller = Thread.currentThread()
        return object : AbstractList<T>() {
            override val size get() = items.size.also { note() }

            override fun get(index: Int): T = items[index].also { note() }

            private fun note() {
                val reads = if (Thread.currentThread() == caller) readsOfCaller else readsOfEngine
                reads.incrementAndGet()
            }
        }
    }

    companion object {
        private val FILTERS = VariableKey("filters")
        private val VARIABLES =
            listOf(
                jobVariable(),
                queryVariable("host", query = "\$job/\$__searchFilter"),
                Variable.Filters(
                    name = FILTERS.name,
                    label = null,
                    isHidden = false,
                    saved = VariableValue.Filtered(emptyList()),
                    sourceUid = "prom",
                ),
            )

        private val OF_VIEWER =
            mapOf<String, Question>(
                "resolve(Profile, Dashboard, VariableSelection, TimeWindow, EarlierResolution)" to
                    { view -> resolve(view.resolved.dashboard) },
                "resolutions(Profile, Dashboard, VariableSelection, TimeWindow, EarlierResolution)" to { view ->
                    val steps =
                        viewer.resolutions(
                            profile = SAMPLE_PROFILE,
                            dashboard = view.resolved.dashboard,
                            selection = VariableSelection(),
                            window = LAST_HOUR,
                        )
                    steps.toList()
                },
                "panels(DashboardView)" to { view -> viewer.panels(view).first() },
                "samePanels(DashboardView, DashboardView)" to { view -> viewer.samePanels(view, earlier = view) },
                "expressions(DashboardView, String)" to { view -> viewer.expressions(view, PanelKey("1")) },
                "links(DashboardView, String)" to { view -> viewer.links(view, PanelKey("1")) },
                "logs(DashboardView, String)" to { view -> viewer.logs(view, PanelKey("1")) },
                "events(EventRequest)" to { view -> viewer.events(requestOf(view.resolved)).first() },
            )
        private val OF_EDITOR =
            mapOf<String, Question>(
                "search(DashboardView, VariableKey, String)" to
                    { view -> editor.search(view, VariableKey("host"), "no") },
                "labels(DashboardView, VariableKey)" to { view -> editor.labels(view, FILTERS) },
                "values(DashboardView, VariableKey, String)" to { view -> editor.values(view, FILTERS, "job") },
                "operators(DashboardView, VariableKey)" to { view -> editor.operators(view, FILTERS) },
            )
        private val OF_READER =
            mapOf<String, Question>(
                "panels(Profile, String, VariableSelection, TimeWindow)" to { reader.panels(SAMPLE_PROFILE, "node") },
                "read(Profile, String, String, VariableSelection, TimeWindow)" to
                    { reader.read(SAMPLE_PROFILE, "node", PanelKey("1")) },
            )

        // It only gives the result of the catalog or of the store, which have their own threads.
        private const val WITHOUT_CALCULATION = "open(Profile, String)"

        @JvmStatic
        @Parameters(name = "{0}")
        fun parameters(): List<Array<Any>> =
            questions(DashboardViewer::class.java, OF_VIEWER) +
                questions(VariableEditor::class.java, OF_EDITOR) +
                questions(PanelReader::class.java, OF_READER)

        // The compiler adds a hash to the name of a function that has a value class, and a parameter for `suspend`.
        private fun signatureOf(function: Method): String =
            (function.parameterTypes.toList() - Continuation::class.java)
                .joinToString(prefix = function.name.substringBefore('-') + "(", postfix = ")") { it.simpleName }

        private fun questions(
            contract: Class<*>,
            questions: Map<String, Question>,
        ): List<Array<Any>> {
            val functions = contract.methods.filterNot { it.isSynthetic }.map(::signatureOf)
            val missing = functions.toSet() - questions.keys - WITHOUT_CALCULATION
            check(missing.isEmpty()) { "Add $missing of ${contract.simpleName} to this test." }
            return questions.map { (name, question) -> arrayOf("${contract.simpleName}.$name", question) }
        }
    }
}
