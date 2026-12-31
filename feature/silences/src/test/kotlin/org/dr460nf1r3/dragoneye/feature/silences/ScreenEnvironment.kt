package org.dr460nf1r3.dragoneye.feature.silences

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.dr460nf1r3.dragoneye.core.alerts.ConfirmationGuard
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceActions
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceScope
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceWrites
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormLoader
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormViewModel
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormWrites
import org.dr460nf1r3.dragoneye.feature.silences.list.SilenceFeed
import org.dr460nf1r3.dragoneye.feature.silences.list.SilenceListViewModel
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceTemplateKey
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblems
import org.dr460nf1r3.dragoneye.feature.silences.template.SilenceTemplateViewModel
import org.dr460nf1r3.dragoneye.feature.silences.template.TemplateListViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceTemplateStore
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
    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC),
    private val server: SilenceControl = ReplacingControl(silences, clock),
    dispatcher: CoroutineDispatcher = Dispatchers.Unconfined,
) {
    val source = FakeAlertSource()
    val store = FakeKeptStore()
    val templates = FakeSilenceTemplateStore()
    val network = FakeDeviceNetwork()
    val appLock = FakeAppLockSettings()
    val unlock = FakeDeviceUnlock()
    val sessions = FakeSessions().apply { setState(PROFILE.id, SIGNED_IN) }
    private val drafts = SilenceDrafts(clock)
    private val owners = FakeProfileOwners(sessions, profiles)
    val problems = SilenceProblems(owners)
    val prefilled = FakePrefilledWrites()
    val changes = SilenceChanges()
    val actions =
        SilenceActions(
            remote = RemoteControl(source, server, ConfirmationGuard(appLock, unlock)),
            silences = server,
            silenceChanges = changes,
            writes = SilenceWrites(owners, problems, SilenceScope(dispatcher)),
            clock = clock,
        )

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

    fun templateList() = TemplateListViewModel(own = profiles.own(sessions), store = templates)

    fun template(
        key: SilenceTemplateKey,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = SilenceTemplateViewModel(key = key, own = profiles.own(sessions), store = templates, savedState = saved)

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
        writes = SilenceFormWrites(actions, prefilled),
        clock = clock,
        savedState = saved,
    )
}
