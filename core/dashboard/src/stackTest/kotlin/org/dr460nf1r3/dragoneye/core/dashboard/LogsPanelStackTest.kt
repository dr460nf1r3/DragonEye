package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.dashboard.logs.logLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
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
import org.junit.Test

/** Reads the known lines of `dev/stack/loki-lines.json` through the dashboard `logs.json`. */
class LogsPanelStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `a panel shows the lines of an instance, the newest first`() =
        signedIn {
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
        signedIn {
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
        signedIn {
            val lines = lines("Two queries")

            assertEquals("The second query has a limit of one line", listOf("node", "missing"), jobsOf(lines))
            assertEquals("/dev/vda1", lines.first().parsed["device"])
        }

    @Test
    fun `a panel has its own time range`() = signedIn { assertEquals(emptyList<LogLine>(), lines("Own time range")) }

    @Test
    fun `lines of another data source or without Loki in the profile have a placeholder`() =
        signedIn {
            val withoutLoki = profile.copy(lokiUid = null)

            assertEquals(listOf("Not Loki" to Reason.LOG_SOURCE), app.resolved(profile, UID).placeholders())
            assertEquals(
                setOf(Reason.LOG_SOURCE, Reason.NO_LOKI),
                app
                    .resolved(withoutLoki, UID)
                    .placeholders()
                    .map { it.second }
                    .toSet(),
            )
        }

    @Test
    fun `the saved dashboard has no log line`() =
        signedIn {
            app.catalog.setStarred(profile, UID, isStarred = true).expectSuccess()
            val states = app.statesByTitle(profile, app.resolved(profile, UID))
            app.catalog.setStarred(profile, UID, isStarred = false).expectSuccess()

            val offline = app.restartedWithoutConnection()
            val saved = offline.viewer.open(profile, UID).expectSuccess() as OpenDashboard.Snapshot
            val titles =
                saved.snapshot.resolved.rows
                    .flatMap { it.panels }
                    .associate { it.key to it.title }

            assertEquals(5, (states.getValue("Lines in a table") as PanelState.Ready).data.logLines().size)
            assertEquals(
                listOf("Up"),
                saved.snapshot.panels.keys
                    .map(titles::get),
            )
            val text = SnapshotFormat.encode(saved.snapshot)
            listOf("disk almost full", "scrape finished", "req-0002").forEach { assertFalse(it, it in text) }
        }

    private fun signedIn(test: suspend TestScope.() -> Unit) =
        runTest {
            assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, TestStack.serviceToken))
            test()
        }

    private suspend fun lines(
        title: String,
        vararg values: Pair<String, VariableValue>,
    ): List<LogLine> {
        val state =
            app.statesByTitle(profile, app.resolved(profile, UID, VariableSelection(values.toMap()))).getValue(title)
        check(state is PanelState.Ready) { "The panel has the state $state" }
        assertEquals(emptyMap<String, String>(), state.data.errors)
        return state.data.logLines()
    }

    private fun jobsOf(lines: List<LogLine>) = lines.map { it.stream.labels["job"] }

    private fun ResolvedDashboard.placeholders() =
        rows.flatMap { it.panels }.mapNotNull { panel ->
            (panel.content as? PanelContent.Unsupported)?.let { panel.title to it.reason }
        }

    private companion object {
        const val UID = "dragoneye-logs"
    }
}
