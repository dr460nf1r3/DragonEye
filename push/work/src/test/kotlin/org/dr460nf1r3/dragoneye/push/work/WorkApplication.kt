package org.dr460nf1r3.dragoneye.push.work

import android.app.Application
import androidx.work.WorkManager
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.notify.AlertNotifier
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.core.notify.SilenceNotifier
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceRegistry
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushTransport
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Has the entry point as the app of Hilt has it, so WorkManager can create the workers in its usual way. */
class WorkApplication :
    Application(),
    GeneratedComponentManager<WorkApplication.Graph> {
    val graph = Graph()

    override fun generatedComponent(): Graph = graph

    inner class Graph :
        NotificationWork,
        GeneratedComponent {
        val profiles = FakeProfileStore()
        val store = FakeNotificationStore()
        val alerts = FakeAlertSource()
        val silences = FakeSilenceControl()
        val display = FakeNotificationDisplay()
        val transport = FakePushTransport(PushWay.UNIFIED_PUSH)
        val investigations = ScriptedRun()
        val clock: Clock = Clock.fixed(Instant.parse("2026-12-27T06:00:00Z"), ZoneOffset.UTC)
        private val shownNotifications =
            ShownNotifications(store = store, display = display, profiles = profiles, isSignedIn = { true })
        private val notifier =
            AlertNotifier(
                source = alerts,
                shown = shownNotifications,
                clock = clock,
                investigations = FakeInvestigationStore(),
                listener = { _, _ -> },
            ) { ZoneOffset.UTC }
        private val silenceNotifier by lazy {
            SilenceNotifier(
                silences = silences,
                shown = shownNotifications,
                queue = queue(),
                creator = { Outcome.Success("Dragon") },
            ) { clock.instant().atZone(ZoneOffset.UTC) }
        }
        private val registrar =
            PushRegistrar(
                profiles = profiles,
                store = store,
                registry = FakeDeviceRegistry(),
                accounts = FakeRelayAccountSource(),
                transports = setOf(transport),
            )

        /** The IDs of the silences in the order of their notifications. */
        val shownSilences: List<String>
            get() = display.silencePlans.flatMap { it.show }.map { it.silence.id.value }

        /** The names of the alerts that made a sound or came again, in the order of the refreshes. */
        val shown: List<List<String?>>
            get() = display.plans.map { plan -> plan.show.flatMap { it.alerts }.map { it.labels["alertname"] } }

        override fun profiles() = profiles

        override fun store() = store

        override fun notifier() = notifier

        override fun queue(): RefreshQueue = WorkRefreshQueue(WorkManager.getInstance(this@WorkApplication), clock)

        override fun silences() = silenceNotifier

        override fun investigations() = investigations

        fun schedule() =
            WorkSchedule(
                workManager = WorkManager.getInstance(this@WorkApplication),
                profiles = profiles,
                store = store,
                queue = queue(),
            )

        override fun registrar() = registrar
    }
}
