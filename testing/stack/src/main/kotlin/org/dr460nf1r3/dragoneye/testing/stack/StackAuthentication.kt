package org.dr460nf1r3.dragoneye.testing.stack

import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import java.time.Clock

/** The login of the app as Hilt creates it, but with memory for the encrypted files. */
fun stackAuthentication(): Authentication =
    Authentication(
        transport = Transport(TestStack.client(), FakeTransportTrust(TestStack.trustManager), FakeLocalNetworkAccess()),
        storage = FakeSealedStorage(),
        clock = Clock.systemUTC(),
        logger = FakeLogger(),
    )

/** Signs in to Grafana with the user of the stack, and saves the token of the relay. */
suspend fun Authentication.signInToStack(profile: Profile) {
    val login = sessions.signIn(profile, userName = TestStack.LOCAL_USER, password = TestStack.LOCAL_PASSWORD)
    check(login == LoginResult.SignedIn) { "Grafana refused the login: $login" }
    relayTokens.save(profile, TestStack.relayToken).expectSuccess()
}
