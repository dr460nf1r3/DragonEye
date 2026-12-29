package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.logs.logLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.line.level
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reads the known lines of `dev/stack/loki-lines.json` through the dashboard `logs.json`. */
class LogsPanelStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `a panel shows the lines of an instance, the newest first`() =
        runTest {
            val lines = lines("Lines of an instance")

            assertEquals(
                listOf(LogLevel.ERROR, LogLevel.INFO, LogLevel.WARNING, LogLevel.INFO, LogLevel.INFO),
                lines.map { it.level },
            )
            assertEquals(lines.sortedByDescending { it.time }, lines)
            val newest = lines.first()
            assertEquals("""{"level":"error","msg":"disk read failed","device":"/dev/vda1"}""", newest.text)
            assertEquals("node", newest.stream.labels["job"])
            assertEquals("req-0002", newest.metadata["request_id"])
        }

    /** The dots of an address get two backslashes, and Loki must read them as one sign. */
    @Test
    fun `the variables are in the selector and in the line filter`() =
        runTest {
            val both = "instance" to VariableValue.All
            val search = "search" to VariableValue.Chosen(listOf(VariableOption(text = "disk", value = "disk")))

            assertEquals(9, lines("Lines of an instance", both).size)
            assertEquals(
                listOf("disk read failed", "disk almost full"),
                lines("Lines of an instance", both, search).map {
                    it.text.substringAfter("msg\":\"").substringBefore('"')
                },
            )
        }

    @Test
    fun `puts the lines of two queries together`() =
        runTest {
            val lines = lines("Two queries")

            assertEquals("The second query has a limit of one line", listOf("node", "missing"), jobsOf(lines))
            assertEquals("/dev/vda1", lines.first().parsed["device"])
        }

    @Test
    fun `a panel has its own time range`() = runTest { assertEquals(emptyList<LogLine>(), lines("Own time range")) }

    @Test
    fun `lines of another data source or without Loki in the profile have a placeholder`() =
        runTest {
            val withoutLoki = profile.copy(lokiUid = null)

            assertEquals(listOf("Not Loki" to Reason.LOG_SOURCE), app.openWithToken(profile, UID).placeholders())
            assertEquals(
                setOf(Reason.LOG_SOURCE, Reason.NO_LOKI),
                app
                    .openWithToken(withoutLoki, UID)
                    .placeholders()
                    .map { it.second }
                    .toSet(),
            )
        }

    @Test
    fun `the saved dashboard has no log line`() =
        runTest {
            app.openWithToken(profile, UID)
            app.catalog.setStarred(profile, UID, isStarred = true).expectSuccess()
            val states = app.statesByTitle(profile, app.openWithToken(profile, UID))
            app.writer.flush()
            app.connection.cut()
            val reading =
                app
                    .restarted()
                    .viewer
                    .open(profile, UID)
                    .last()
            val saved = checkNotNull(reading.last).value as OpenDashboard.Snapshot
            app.connection.repair()
            app.catalog.setStarred(profile, UID, isStarred = false).expectSuccess()
            val titles =
                saved.snapshot.resolved.rows
                    .flatMap { it.panels }
                    .associate { it.key to it.title }

            TEXT_PANELS.forEach { title ->
                assertEquals(title, 5, (states.getValue(title) as PanelState.Ready).data.logLines().size)
            }
            assertEquals(
                emptyList<LogLine>(),
                (states.getValue("Text with a query") as PanelState.Ready).data.logLines(),
            )
            val labels = (states.getValue("Lines for each message") as PanelState.Ready).data.labels()
            assertTrue("$labels", "disk almost full" in labels)
            assertEquals(
                setOf("Up", "Lines for each job"),
                saved.snapshot.panels.keys
                    .map(titles::get)
                    .toSet(),
            )
            val text = KEPT_DASHBOARD.encode(saved.snapshot)
            listOf("disk almost full", "scrape finished", "req-0002").forEach {
                assertFalse(it, it in text)
            }
        }

    /** A widget stores what the reader gives, in a file without encryption. */
    @Test
    fun `a surface gets no part of a log line`() =
        runTest {
            app.openWithToken(profile, UID)
            val listed =
                app.reader
                    .panels(profile, UID)
                    .expectSuccess()
                    .panels
                    .filter { it.panel.sentTargets.isNotEmpty() }

            val readings = listed.mapNotNull { app.reader.read(profile, UID, it.panel.key).expectSuccess() }

            val stored = setOf("Up", "Lines for each job")
            assertEquals(stored, readings.map { it.panel.title }.toSet())
            assertTrue(readings.all { it.data.frames.isNotEmpty() })
            val offered = listed.filter { it.refusal == null }
            assertEquals(stored, offered.map { it.panel.title }.toSet())
        }

    private suspend fun lines(
        title: String,
        vararg values: Pair<String, VariableValue>,
    ): List<LogLine> {
        val resolved = app.openWithToken(profile, UID, selection = VariableSelection(values.toMap()))
        val data = app.dataOf(title, profile, resolved)
        assertEquals(emptyMap<String, String>(), data.errors)
        return data.logLines()
    }

    private fun PanelData.labels() = frames.flatMap { it.fields }.flatMap { it.labels.values }

    private fun jobsOf(lines: List<LogLine>) = lines.map { it.stream.labels["job"] }

    private fun ResolvedDashboard.placeholders() =
        rows.flatMap { it.panels }.mapNotNull { panel ->
            (panel.content as? PanelContent.Unsupported)?.let { panel.title to it.reason }
        }

    private companion object {
        const val UID = "dragoneye-logs"
        val TEXT_PANELS =
            listOf(
                "Lines in a table",
                "Line in a stat",
                "Line in a bar gauge",
                "Lines in a timeline",
            )
    }
}
