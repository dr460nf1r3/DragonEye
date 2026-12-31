package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.auth.loginName
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushTransport
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayTokens
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE

internal val HOME = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")
internal val DRAGON = SessionState.SignedIn(UserIdentity("dragon", displayName = null, email = null))

/** The push of one profile, with a relay that the test can stop. */
internal class PushBench(
    scope: CoroutineScope,
) {
    val relay = StoppableRelay()
    val profiles = FakeProfileStore(HOME)
    val store = FakeNotificationStore()
    val login = FakeSessions()
    val display = FakeNotificationDisplay()
    val shown =
        ShownNotifications(
            store = store,
            display = display,
            profiles = profiles,
            isSignedIn = { login.loginName(it) != null },
        )
    val transport = FakePushTransport(PushWay.UNIFIED_PUSH)
    val registrar =
        PushRegistrar(
            profiles = profiles,
            store = store,
            registry = relay,
            accounts = FakeRelayAccountSource(),
            transports = setOf(transport),
        )
    private val exit = RelayExit(registrar, scope)
    val sessions: Sessions =
        SessionsWithPush(sessions = login, profiles = profiles, exit = exit, renew = ::renew)
    val sync = PushSync(registrar = registrar, profiles = profiles, sessions = sessions, scope = scope)
    val savedTokens = FakeRelayTokens()
    val tokens: RelayTokens = RelayTokensWithPush(tokens = savedTokens, exit = exit, sync = sync)

    private fun renew() = sync.onChanged()

    suspend fun device(): DeviceId? = store.state(HOME.id).first().device
}
