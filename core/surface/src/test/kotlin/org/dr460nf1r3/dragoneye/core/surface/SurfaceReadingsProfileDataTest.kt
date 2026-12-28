package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import java.time.Clock
import java.time.ZoneOffset

class SurfaceReadingsProfileDataTest : ProfileDataContract() {
    private val store = FakeSurfaceStore(SurfaceState(widgets = mapOf(1 to WidgetChoice.Alerts(HOME.id))))
    private val sources =
        SurfaceSources(
            store = store,
            profiles = profiles,
            lock = FakeAppLockSettings(),
            logins = { profile -> sessions.userName(profile).then { Outcome.Success(Unit) } },
        )
    override val data =
        SurfaceReadings(
            sources = sources,
            display = FakeSurfaceDisplay(),
            work = FakeSurfaceWork(),
            clock = Clock.fixed(NOW, ZoneOffset.UTC),
        )

    override suspend fun write(profile: Profile) {
        data.onAlerts(profile, Outcome.Success(listOf(alertOf("critical"))))
    }

    override suspend fun hasData(profile: Profile): Boolean =
        store.state.value.alerts[profile.id]
            ?.last != null
}
