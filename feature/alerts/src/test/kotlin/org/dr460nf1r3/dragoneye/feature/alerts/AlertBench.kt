package org.dr460nf1r3.dragoneye.feature.alerts

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.ConfirmationGuard
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionStates
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertControl
import org.dr460nf1r3.dragoneye.feature.alerts.action.SelectionControl
import org.dr460nf1r3.dragoneye.feature.alerts.action.UserDrafts
import org.dr460nf1r3.dragoneye.feature.alerts.detail.AlertDetailViewModel
import org.dr460nf1r3.dragoneye.feature.alerts.detail.EarlierOccurrences
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertReader
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ListFeed
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ProfileAlerts
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListViewModel
import org.dr460nf1r3.dragoneye.feature.alerts.summary.AlertSummaryViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertListSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.dr460nf1r3.dragoneye.testing.fakes.ownAll
import java.time.Clock
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The view models of one run of the app, on top of the fakes. */
internal class AlertBench(
    vararg alerts: Alert,
    profile: Profile? = PROFILE,
    others: List<Profile> = emptyList(),
) {
    val profiles = FakeProfileStore(*(listOfNotNull(profile) + others).toTypedArray())
    val settings = FakeAlertListSettings(hasAll = others.isNotEmpty())
    val source = FakeAlertSource().apply { this.alerts += alerts }
    val silences = FakeSilenceControl()
    private val servers = others.associate { it.id to Server() }
    val appLock = FakeAppLockSettings()
    val unlock = FakeDeviceUnlock()
    val sessions = FakeSessions().apply { setState(PROFILE.id, SIGNED_IN) }
    val store = FakeKeptStore()
    val network = FakeDeviceNetwork()
    val history = FakeAlertHistory { Outcome.Success(HistoryPage(occurrences = emptyList(), next = null)) }
    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    val changes = SilenceChanges()

    fun list(
        saved: SavedStateHandle = SavedStateHandle(),
        silences: SilenceControl = this.silences,
        filter: AlertFilter = AlertFilter(),
    ) = AlertListViewModel(
        filter = filter,
        saved = saved,
        feed = ListFeed(feed(), profiles.ownAll(sessions, settings)) { alerts() },
        control = control(silences),
    )

    /** The Alertmanager of one of the other profiles. */
    fun serverOf(profile: Profile): Server = servers.getValue(profile.id)

    fun detail(alert: Alert) =
        AlertDetailViewModel(
            fingerprint = alert.fingerprint.value,
            own = profiles.own(sessions),
            earlier = EarlierOccurrences(history, clock),
            feed = feed(),
            control = control(silences),
        )

    fun summary() = AlertSummaryViewModel(feed = feed(), control = control(silences))

    private fun feed() = AlertFeed(own = profiles.own(sessions), alerts = alerts())

    private fun alerts() =
        ProfileAlerts(
            reader = AlertReader(sourceOfAll(), silencesOfAll(silences), store),
            changes = changes,
            conditions = feedConditions(clock, network, sessions),
        )

    private fun control(silences: SilenceControl): AlertControl {
        val all = silencesOfAll(silences)
        val remote = RemoteControl(sourceOfAll(), all, ConfirmationGuard(appLock, unlock))
        val drafts = UserDrafts(sessions, SilenceDrafts(clock), clock)
        val states = ActionStates(changes)
        return AlertControl(
            source = sourceOfAll(),
            remote = remote,
            silences = all,
            drafts = drafts,
            states = states,
            selection =
                SelectionControl(
                    source = sourceOfAll(),
                    remote = remote,
                    silences = all,
                    drafts = drafts,
                    states = states,
                ),
        )
    }

    private fun sourceOfAll() =
        object : AlertSource by source {
            override suspend fun alerts(profile: Profile): Outcome<List<Alert>> =
                (servers[profile.id]?.source ?: source).alerts(profile)
        }

    private fun silencesOfAll(first: SilenceControl) =
        object : SilenceControl {
            private fun of(profile: Profile) = servers[profile.id]?.silences ?: first

            override suspend fun silences(profile: Profile) = of(profile).silences(profile)

            override suspend fun save(
                profile: Profile,
                draft: SilenceDraft,
            ) = of(profile).save(profile, draft)

            override suspend fun expire(
                profile: Profile,
                id: SilenceId,
            ) = of(profile).expire(profile, id)
        }

    class Server {
        val source = FakeAlertSource()
        val silences = FakeSilenceControl()
    }
}

/** Collects like a visible screen. */
internal fun TestScope.show(state: Flow<Any>) {
    backgroundScope.launch { state.collect {} }
    settle()
}

/** Runs what is due, but does not reach the next refresh by the clock. */
internal fun TestScope.settle(duration: Duration = 1.milliseconds) {
    advanceTimeBy(duration)
    runCurrent()
}
