package org.dr460nf1r3.dragoneye.data.relay

import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertTrue
import java.time.Clock

/** The login of the app as Hilt creates it, but with memory for the encrypted files. */
internal fun stackAuthentication(): Authentication =
    Authentication(
        transport = Transport(TestStack.client(), FakeTransportTrust(TestStack.trustManager), FakeLocalNetworkAccess()),
        storage = FakeSealedStorage(),
        clock = Clock.systemUTC(),
        logger = FakeLogger(),
    )

internal fun assertForbidden(answer: Outcome<*>) {
    assertTrue("$answer", (answer as? Outcome.Failure)?.error is StackError.Forbidden)
}
