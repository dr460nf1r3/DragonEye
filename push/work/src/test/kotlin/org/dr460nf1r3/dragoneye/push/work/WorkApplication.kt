package org.dr460nf1r3.dragoneye.push.work

import android.app.Application
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import org.dr460nf1r3.dragoneye.core.notify.AlertNotifier
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceRegistry
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushTransport
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Has the entry point as the app of Hilt has it, so WorkManager can create the workers in its usual way. */
class WorkApplication :
    Application(),
    GeneratedComponentManager<WorkApplication.Graph> {
    val graph = Graph()

    override fun generatedComponent(): Graph = graph

    class Graph :
        NotificationWork,
        GeneratedComponent {
        val profiles = FakeProfileStore()
        val store = FakeNotificationStore()
        val alerts = FakeAlertSource()
        val display = FakeNotificationDisplay()
        val transport = FakePushTransport(PushWay.UNIFIED_PUSH)
        private val clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)
        private val notifier =
            AlertNotifier(source = alerts, store = store, display = display, clock = clock) { ZoneOffset.UTC }
        private val registrar =
            PushRegistrar(
                profiles = profiles,
                store = store,
                registry = FakeDeviceRegistry(),
                accounts = FakeRelayAccountSource(),
                transports = setOf(transport),
            )

        /** The names of the alerts that made a sound or came again, in the order of the refreshes. */
        val shown: List<List<String?>>
            get() = display.plans.map { plan -> plan.show.flatMap { it.alerts }.map { it.labels["alertname"] } }

        override fun profiles() = profiles

        override fun store() = store

        override fun notifier() = notifier

        override fun registrar() = registrar
    }
}
