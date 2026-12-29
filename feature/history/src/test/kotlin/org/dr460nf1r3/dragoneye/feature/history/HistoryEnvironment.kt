package org.dr460nf1r3.dragoneye.feature.history

import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.history.timeline.HistoryReader
import org.dr460nf1r3.dragoneye.feature.history.timeline.HistoryViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** The view model on top of the fakes. The test moves the time with [now]. */
internal class HistoryEnvironment(
    vararg profiles: Profile = arrayOf(PROFILE),
    answer: suspend (HistoryQuery) -> Outcome<HistoryPage> = { page() },
) {
    val sessions = FakeSessions()
    val profiles = FakeProfileStore(*profiles)
    val history = FakeAlertHistory(answer)
    val alerts = FakeAlertSource()
    var now: Instant = NOW

    private val clock =
        object : Clock() {
            override fun instant(): Instant = now

            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId): Clock = this
        }

    val network = FakeDeviceNetwork()

    fun open(
        fingerprint: String? = null,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = HistoryViewModel(
        key = HistoryKey(fingerprint),
        saved = saved,
        own = profiles.own(sessions),
        reader = HistoryReader(history, alerts),
        network = network,
        clock = clock,
    )
}
