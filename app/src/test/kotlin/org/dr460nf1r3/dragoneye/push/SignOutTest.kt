package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock

/** The sessions as the app builds them. */
class SignOutTest {
    @Test
    fun `a sign-out asks each store, and a full one does not stop it`() =
        runTest {
            val bench = PushBench(backgroundScope)
            val transport =
                Transport(
                    client = OkHttpClient(),
                    trust =
                        object : TransportTrust {
                            override fun trustManager(includesUserStore: Boolean) = error("No request")
                        },
                    localNetwork = FakeLocalNetworkAccess(),
                    network = FakeDeviceNetwork(),
                )
            val pending = FakePendingEnds()
            val authentication =
                Authentication(
                    transport = transport,
                    storage = FakeSealedStorage(),
                    endedLogins = pending,
                    clock = Clock.systemUTC(),
                    logger = FakeLogger(),
                )
            val stores = List(2) { FakeProfileData() }
            stores.first().isFailing = true
            val sessions =
                PushModule.sessions(
                    authentication = authentication,
                    profiles = bench.profiles,
                    data = profileDataOf(pending) { stores.toSet() },
                    exit = RelayExit(bench.registrar, backgroundScope),
                    sync = { bench.sync },
                )

            assertEquals(Outcome.Success(Unit), sessions.signOut(HOME.id))

            assertEquals(List(2) { listOf(HOME.id to ProfileEnd.SIGNED_OUT) }, stores.map { it.ends })
            assertEquals(setOf(PendingEnd(HOME.id, ProfileEnd.SIGNED_OUT)), pending.ends.first())
        }
}
