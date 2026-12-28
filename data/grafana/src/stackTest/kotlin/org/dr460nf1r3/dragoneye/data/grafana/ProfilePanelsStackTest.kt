package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.junit.Assert.assertEquals
import org.junit.Test

/** The profiles and the traces of a real Grafana. */
class ProfilePanelsStackTest {
    private val http = StackHttp(StackUser.VIEWER)

    @Test
    fun `a flame graph has its levels, its costs and its names`() =
        runBlocking {
            val panel = stackPanel(http, uid = "dragoneye-profiles", title = "Profile")
            val fields = textsOf(panel)

            assertEquals(FlameGraphContent(isGraphOnly = false), panel.content)
            assertEquals(listOf("0", "1", "2", "3", "1"), fields["level"])
            assertEquals(listOf("100", "70", "60", "20", "30"), fields["value"])
            assertEquals(listOf("0", "10", "40", "20", "30"), fields["self"])
            assertEquals(listOf("total", "main", "work", "hash", "idle"), fields["label"])
        }

    @Test
    fun `a trace has its spans with their parents, times and attributes`() =
        runBlocking {
            val panel = stackPanel(http, uid = "dragoneye-profiles", title = "Trace")
            val fields = textsOf(panel)

            assertEquals(TracesContent, panel.content)
            assertEquals(listOf("a", "b", "c"), fields["spanID"])
            assertEquals(listOf("a", "b"), fields["parentSpanID"]?.drop(1))
            assertEquals(listOf("1767225600000", "1767225600010", "1767225600030"), fields["startTime"])
            assertEquals(listOf("0", "0", "2"), fields["statusCode"])
            assertEquals("""[{"key":"db.rows","value":3}]""", fields["tags"]?.last())
        }

    private suspend fun textsOf(panel: Panel) =
        panel
            .stackData(http)
            .frames
            .single()
            .fields
            .associate { it.name to it.texts() }
}
