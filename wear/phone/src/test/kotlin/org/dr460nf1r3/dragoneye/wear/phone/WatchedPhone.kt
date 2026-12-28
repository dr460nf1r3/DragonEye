package org.dr460nf1r3.dragoneye.wear.phone

import android.app.Application
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.wear.WatchRequests
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.PhoneOfWatch
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-12-28T14:00:00Z")

/** Takes the place of the application with Hilt. */
internal class WatchedPhone :
    Application(),
    GeneratedComponentManager<Any> {
    val graph = Graph()

    override fun generatedComponent() = graph

    class Graph :
        GeneratedComponent,
        WearObjects {
        val profiles = FakeProfileStore(SAMPLE_PROFILE)
        val dataLayer = FakePhoneDataLayer()
        val outlet = DataLayerOutlet(dataLayer)
        val surfaces = FakeSurfaceStore()

        /** How often the phone asked the server. */
        var reads = 0
            private set

        /** Runs before each answer of the server. */
        var whileReading: suspend () -> Unit = {}

        val server = FakeAlertSource()
        private val countedServer =
            object : AlertSource by server {
                override suspend fun alerts(profile: Profile): Outcome<List<Alert>> {
                    reads++
                    whileReading()
                    return server.alerts(profile)
                }
            }
        val phone =
            PhoneOfWatch(
                profiles = profiles,
                outlet = outlet,
                server = countedServer,
                clock = FakeClock(NOW),
            )

        override fun requests(): WatchRequests = phone.requests

        override fun presence() = WatchPresence(dataLayer, surfaces, phone.follower)

        override fun dataLayer(): PhoneDataLayer = dataLayer

        @OptIn(ExperimentalCoroutinesApi::class)
        override fun scope() = WearScope(UnconfinedTestDispatcher())
    }
}
