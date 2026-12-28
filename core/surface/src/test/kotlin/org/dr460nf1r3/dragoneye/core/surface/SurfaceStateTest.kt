package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.junit.Assert.assertEquals
import org.junit.Test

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
        assertEquals(
            listOf("SIGNED_OUT", "UNREACHABLE", "GONE", "LOG_LINES", "UNSUPPORTED", "FAILED"),
            ReadProblem.entries.map { problem -> Json.encodeToString(problem).trim('"') },
        )
    }
}
