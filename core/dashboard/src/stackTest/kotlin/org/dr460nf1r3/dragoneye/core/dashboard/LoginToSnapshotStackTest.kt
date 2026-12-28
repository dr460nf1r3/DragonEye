package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionText
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.stack.ScriptedBrowser
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration

private const val NODE = "dragoneye-node"
private const val PANEL_WIDTH = 1_000

/** What a user does with the app, from the login to the look at the saved data on the way home. */
class LoginToSnapshotStackTest {
    private val clock = Clock.systemUTC()
    private val app = WiredApp()

    @Test
    fun `a login with OIDC`() =
        runTest {
            val profile = TestStack.profile
            val login = app.sessions.beginLogin(profile).value()
            val redirect = ScriptedBrowser(StackUser.VIEWER).authorize(login.authorizationUrl)

            assertEquals(LoginResult.SignedIn, app.sessions.completeLogin(redirect))

            assertEverythingWorks(profile)
        }

    @Test
    fun `a login with a user and a password of Grafana`() =
        runTest {
            val profile = TestStack.profile.copy(login = LoginMethod.Password)
            val result =
                app.sessions.signIn(
                    profile = profile,
                    userName = TestStack.LOCAL_USER,
                    password = TestStack.LOCAL_PASSWORD,
                )

            assertEquals(LoginResult.SignedIn, result)

            assertEverythingWorks(profile)
        }

    @Test
    fun `a login with the token of a service account`() =
        runTest {
            val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

            assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, TestStack.serviceToken))

            assertEverythingWorks(profile)
        }

    private suspend fun assertEverythingWorks(profile: Profile) {
        app.setStarred(profile, isStarred = true)
        val dashboard = app.open(profile)
        val resolved = app.resolve(profile, dashboard)
        val answers = app.answersOfPanelsWithQuery(profile, resolved)

        val (instance, top) = listOf("instance", "top").map { resolved.variable(it) }
        assertEquals(VariableValue.All, instance.value)
        assertEquals(listOf("127.0.0.1:9100"), instance.options.map { it.value })
        assertEquals("5", top.chosen.selectionText())
        assertTrue("No panel has a query", answers.isNotEmpty())
        answers.forEach { (key, state) -> assertTrue("$key: $state", state.hasNumbers()) }

        app.writer.flush()
        assertStaysOffline(profile, dashboard, answers.keys)
    }

    private suspend fun assertStaysOffline(
        profile: Profile,
        dashboard: Dashboard,
        panels: Set<PanelKey>,
    ) {
        app.connection.cut()
        val cutAt = clock.instant()
        val offline = app.restarted()
        assertEquals(Outcome.Failure(StackError.Unreachable), offline.catalog.search(profile, text = ""))
        val reading = offline.viewer.open(profile, NODE).last()

        val last = checkNotNull(reading.last)
        val snapshot = (last.value as OpenDashboard.Snapshot).snapshot
        assertEquals(StackError.Unreachable, reading.problem)
        assertTrue("The age counts from ${last.readAt}", last.readAt in cutAt - Duration.ofMinutes(1)..cutAt)
        assertEquals(dashboard.title, snapshot.resolved.dashboard.title)
        assertEquals(panels, snapshot.panels.keys)
        assertEquals(snapshot, KEPT_DASHBOARD.decode(KEPT_DASHBOARD.encode(snapshot)))

        val refused = offline.catalog.setStarred(profile, NODE, isStarred = false)
        assertEquals(Outcome.Failure(StackError.Unreachable), refused)
        app.connection.repair()
        offline.open(profile)
        offline.setStarred(profile, isStarred = false)
    }

    private suspend fun WiredApp.setStarred(
        profile: Profile,
        isStarred: Boolean,
    ) {
        catalog.setStarred(profile, NODE, isStarred).value()
        val listed = catalog.search(profile, text = "").value().single { it.uid == NODE }
        assertEquals(isStarred, listed.isStarred)
    }

    private suspend fun WiredApp.open(profile: Profile): Dashboard {
        val dashboard = openLive(profile, NODE)
        assertTrue(dashboard.isStarred)
        assertFalse(dashboard.rows.isEmpty())
        return dashboard
    }

    private suspend fun WiredApp.resolve(
        profile: Profile,
        dashboard: Dashboard,
    ): ResolvedDashboard {
        val outcome =
            viewer.resolve(
                profile = profile,
                dashboard = dashboard,
                selection = VariableSelection(),
                window = dashboard.window,
            )
        return outcome.value()
    }

    private suspend fun WiredApp.answersOfPanelsWithQuery(
        profile: Profile,
        resolved: ResolvedDashboard,
    ): Map<PanelKey, PanelState> {
        val panels = resolved.rows.flatMap { it.panels }.filter { it.targets.isNotEmpty() }
        val view =
            DashboardView(
                profile = profile,
                resolved = resolved,
                window = resolved.dashboard.window,
                refresh = null,
                widths = panels.associate { it.key to PANEL_WIDTH },
            )
        return viewer.panels(view).last()
    }

    private fun ResolvedDashboard.variable(name: String): ResolvedVariable =
        variables.single { it.variable.name == name }

    private fun PanelState.hasNumbers(): Boolean =
        this is PanelState.Ready &&
            data.errors.isEmpty() &&
            data.frames
                .asSequence()
                .flatMap { it.fields }
                .map { it.column }
                .filterIsInstance<Column.Numbers>()
                .any { it.values.any() }

    private fun <T> Outcome<T>.value(): T =
        when (this) {
            is Outcome.Success -> value
            is Outcome.Failure -> throw AssertionError("The stack gave $error")
        }
}
