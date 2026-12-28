package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

/** What the diagrams of the app need from a real Grafana: their options, their frames and its static files. */
class DiagramPanelsStackTest {
    private val http = StackHttp(StackUser.VIEWER)
    private val files = PublicFiles(http)

    @Test
    fun `a node graph has its nodes, its edges and its icon`() =
        runTest {
            val panel = panel("Services")
            val (nodes, edges) = panel.data().frames

            assertEquals(NodeGraphContent(), panel.content)
            assertEquals(listOf("nodes", "edges"), listOf(nodes.refId, edges.refId))
            assertEquals(listOf("gate", "shop", "pay", "db"), nodes.fields.single { it.name == "id" }.texts())
            assertEquals(listOf("shop", "pay", "db", "db"), edges.fields.single { it.name == "target" }.texts())
            val icon =
                nodes.fields
                    .single { it.name == "icon" }
                    .texts()
                    .last()
                    .orEmpty()
            assertTrue("<svg" in files.text(TestStack.profile, "img/icons/unicons/$icon.svg").value())
        }

    private suspend fun panel(title: String): Panel =
        GrafanaDashboardCatalog(http, ParserThreads())
            .load(TestStack.profile, "dragoneye-diagrams")
            .value()
            .rows
            .flatMap { it.panels }
            .single { it.title == title }

    private suspend fun Panel.data(): PanelData {
        val end = Clock.systemUTC().instant()
        val request =
            PanelRequest(
                targets = targets,
                range = TimeRange(start = end.minusSeconds(60), end = end),
                intervalMilliseconds = 1_000,
                maxDataPoints = 60,
                zone = ZoneOffset.UTC,
            )
        return GrafanaPanelQueries(http, ParserThreads()).run(TestStack.profile, request).value()
    }

    private fun Field.texts() = List(column.size) { column.cellAt(it).plainText() }
}
