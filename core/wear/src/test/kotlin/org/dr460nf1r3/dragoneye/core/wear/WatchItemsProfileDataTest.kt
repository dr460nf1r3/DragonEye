package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeWatchDebts
import org.dr460nf1r3.dragoneye.testing.fakes.FakeWatchOutlet
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import java.time.Clock
import java.time.ZoneOffset

class WatchItemsProfileDataTest : ProfileDataContract() {
    private val outlet = FakeWatchOutlet()
    private val logins =
        WatchSources(profiles, FakeAppLockSettings()) { id -> sessions.userName(id).then { Outcome.Success(Unit) } }
    override val data = WatchItems(outlet, FakeWatchDebts())
    private val publisher = WatchPublisher(data, logins, Clock.fixed(NOW, ZoneOffset.UTC))

    override suspend fun write(profile: Profile) {
        publisher.onAlerts(profile, Outcome.Success(listOf(alert())))
    }

    override suspend fun hasData(profile: Profile): Boolean = outlet.items()?.get(profile.id)?.content != null
}
