package org.dr460nf1r3.dragoneye.data.health

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrometheusHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayStatusSource
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** The other services have their stack tests in the modules that read them. */
@RunWith(Parameterized::class)
class GrafanaHealthStackTest(
    user: StackUser,
) {
    private val source =
        LiveStackHealth(
            grafana = GrafanaHealthSource(StackHttp(user)),
            prometheus = FakePrometheusHealthSource(),
            alerts = FakeAlertSource(),
            relay = FakeRelayStatusSource(),
        )

    @Test
    fun `gives the version and the health of Grafana`() =
        runTest {
            val health = source.read(TestStack.profile).grafana

            assertEquals(Reading.Known(GrafanaHealth(version = "13.4.0", isDatabaseWorking = true)), health)
        }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun users(): List<StackUser> = StackUser.entries
    }
}
