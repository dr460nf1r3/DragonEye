package org.dr460nf1r3.dragoneye.feature.silences

import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.alerts.ConfirmationGuard
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceActions
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormLoader
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormViewModel
import org.dr460nf1r3.dragoneye.feature.silences.list.SilenceFeed
import org.dr460nf1r3.dragoneye.feature.silences.list.SilenceListViewModel
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.Clock
import java.time.ZoneOffset

internal val PROFILE = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager")

/** The view models of one run of the app, on top of the fakes. The [server] can differ from [silences] in one call. */
internal class ScreenEnvironment(
    val profiles: FakeProfileStore = FakeProfileStore(PROFILE),
    val silences: FakeSilenceControl = FakeSilenceControl(),
    private val server: SilenceControl = silences,
) {
    val source = FakeAlertSource()
    val store = FakeKeptStore()
    val network = FakeDeviceNetwork()
    val appLock = FakeAppLockSettings()
    val unlock = FakeDeviceUnlock()
    val sessions = FakeSessions().apply { setState(PROFILE.id, SIGNED_IN) }
    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val drafts = SilenceDrafts(clock)
    val actions = SilenceActions(RemoteControl(source, server, ConfirmationGuard(appLock, unlock)), server, clock)

    fun list() =
        SilenceListViewModel(
            own = profiles.own(sessions),
            feed =
                SilenceFeed(
                    own = profiles.own(sessions),
                    control = server,
                    store = store,
                    conditions = feedConditions(clock, network, sessions),
                ),
            actions = actions,
            drafts = drafts,
        )

    fun form(
        key: SilenceFormKey = SilenceFormKey(),
        saved: SavedStateHandle = SavedStateHandle(),
    ) = SilenceFormViewModel(
        key = key,
        own = profiles.own(sessions),
        loader =
            SilenceFormLoader(
                sessions = sessions,
                source = source,
                silences = server,
                drafts = drafts,
                clock = clock,
            ),
        actions = actions,
        clock = clock,
        savedState = saved,
    )
}
