package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.junit.Assert.assertEquals
import org.junit.Test

private val WEB = VariableValue.Chosen(listOf(VariableOption(text = "web-1", value = "web-1")))
private val CPU_OF_WEB = HOME_CPU.copy(selection = VariableSelection(mapOf("host" to WEB)))

class SurfaceStateTest {
    private val state =
        SurfaceState(
            widgets = mapOf(1 to HOME_CPU, 2 to HOME_ALERTS),
            alerts = mapOf(HOME.id to readAt(TWO_CRITICAL), OFFICE.id to readAt(TWO_CRITICAL)),
            stats = mapOf(1 to readAt(CPU)),
        )

    @Test
    fun `another panel does not get the value of the old one`() {
        val other = HOME_CPU.copy(panel = PanelKey("8"))

        assertEquals(emptyMap<Any, Any>(), state.choose(1, other).stats)
        assertEquals(other, state.choose(1, other).widgets[1])
        assertEquals(state, state.choose(1, HOME_CPU))
    }

    @Test
    fun `a removed widget leaves nothing`() {
        assertEquals(state.copy(widgets = mapOf(2 to HOME_ALERTS), stats = emptyMap()), state.remove(1))
    }

    @Test
    fun `a deleted profile leaves no value`() {
        assertEquals(
            state.copy(alerts = mapOf(OFFICE.id to readAt(TWO_CRITICAL)), stats = emptyMap()),
            state.forget(HOME.id),
        )
        assertEquals(state.stats, state.forget(OFFICE.id).stats)
    }

    /** Without them the widget would show a value that the user did not choose, and it could not say so. */
    @Test
    fun `a widget with values of a user who left asks for its choice again`() {
        val own = state.copy(widgets = state.widgets + (3 to CPU_OF_WEB) + (4 to CPU_OF_WEB.copy(profile = OFFICE.id)))

        assertEquals(own.widgets - 3, own.signOut(HOME.id).widgets)
    }

    @Test
    fun `a deleted profile leaves no value of a variable, but the widget can still say what happened`() {
        val own = state.copy(widgets = mapOf(3 to CPU_OF_WEB))

        assertEquals(mapOf(3 to HOME_CPU), own.forget(HOME.id).widgets)
        assertEquals(own.widgets, own.forget(OFFICE.id).widgets)
    }

    @Test
    fun `the stored values of the variables do not change their format`() {
        val stored =
            """
            {"type":"stat","profile":"home","dashboard":"nodes","panel":"7",
            "selection":{"values":{"host":{"type":"org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue.Chosen","options":[{"text":"web-1","value":"web-1"}]}}}}
            """.trimIndent().replace(oldValue = "\n", newValue = "")

        assertEquals(stored, Json.encodeToString<WidgetChoice>(CPU_OF_WEB))
        assertEquals(CPU_OF_WEB, Json.decodeFromString<WidgetChoice>(stored))
    }

    @Test
    fun `a chart leaves with its widget, its choice and its profile`() {
        val charts = SurfaceState(widgets = mapOf(3 to HOME_CHART), charts = mapOf(3 to readAt(CPU_CHART)))
        val other = HOME_CHART.copy(panel = PanelKey("8"))

        assertEquals(SurfaceState(widgets = mapOf(3 to other)), charts.choose(3, other))
        assertEquals(SurfaceState(), charts.remove(3))
        assertEquals(SurfaceState(widgets = mapOf(3 to HOME_CHART)), charts.forget(HOME.id))
        assertEquals(charts, charts.forget(OFFICE.id))
    }

    @Test
    fun `the stored format of a chart does not change`() {
        val charts = SurfaceState(widgets = mapOf(3 to HOME_CHART), charts = mapOf(3 to readAt(CPU_CHART)))
        val stored =
            """
            {"widgets":{"3":{"type":"chart","profile":"home","dashboard":"nodes","panel":"7"}},
            "charts":{"3":{"last":{"value":"42%","readAt":"2026-12-27T14:00:00Z"}}}}
            """.trimIndent().replace(oldValue = "\n", newValue = "")

        assertEquals(stored, Json.encodeToString(charts))
        assertEquals(charts, Json.decodeFromString<SurfaceState>(stored))
    }

    /** An update of the app must still read the file, or each widget asks for its choice again. */
    @Test
    fun `the stored format does not change`() {
        val stored =
            """
            {"widgets":{"1":{"type":"stat","profile":"home","dashboard":"nodes","panel":"7"},"2":{"type":"alerts","profile":"home"}},
            "alerts":{"home":{"last":{"value":{"bySeverity":{"CRITICAL":2}},"readAt":"2026-12-27T14:00:00Z"}},
            "office":{"last":{"value":{"bySeverity":{"CRITICAL":2}},"readAt":"2026-12-27T14:00:00Z"}}},
            "stats":{"1":{"last":{"value":{"title":"CPU","values":[{"name":"web-1","text":"82%","meaning":"WARNING"}]},
            "readAt":"2026-12-27T14:00:00Z"}}}}
            """.trimIndent().replace(oldValue = "\n", newValue = "")

        assertEquals(stored, Json.encodeToString(state))
        assertEquals(state, Json.decodeFromString<SurfaceState>(stored))
        val debts = """{"watchDebts":{"home":null,"office":"SIGNED_OUT"},"watchUpdates":["home"]}"""
        val owing =
            SurfaceState(
                watchDebts = mapOf(HOME.id to null, OFFICE.id to ReadProblem.SIGNED_OUT),
                watchUpdates = setOf(HOME.id),
            )
        assertEquals(debts, Json.encodeToString(owing))
        assertEquals(
            listOf("SIGNED_OUT", "UNREACHABLE", "GONE", "LOG_LINES", "UNSUPPORTED", "FAILED"),
            ReadProblem.entries.map { problem -> Json.encodeToString(problem).trim('"') },
        )
    }
}
