package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the fake and the relay must have in common. */
abstract class DeviceRegistryContract {
    protected abstract val registry: DeviceRegistry

    /** A profile that can use its relay. */
    protected abstract val profile: Profile
    private val device = DeviceId.random()

    @Test
    fun `a device registers, replaces its endpoint and leaves two times`() =
        runTest {
            val offer = registry.offer(profile).expectSuccess()
            listOf("up1", "up2").forEach { name ->
                registry.register(profile, device, registrationOf(name, offer.vapidKey)).expectSuccess()
            }

            repeat(times = 2) { registry.remove(profile, device).expectSuccess() }
        }

    @Test
    fun `a profile without a relay finds nothing`() =
        runTest {
            val local = profile.copy(relayUrl = null)

            val answers =
                listOf(
                    registry.offer(local),
                    registry.register(local, device, registrationOf("up1", key = "key")),
                    registry.remove(local, device),
                )

            assertEquals(List(answers.size) { Outcome.Failure(StackError.NotFound) }, answers)
        }

    private fun registrationOf(
        name: String,
        key: String,
    ) = DeviceRegistration(
        endpoint =
            PushEndpoint.UnifiedPush(
                url = "https://push.example.org/$name",
                publicKey = key,
                auth = "A".repeat(22),
            ),
        matchers = listOf(LabelMatcher(name = "team", value = name)),
    )
}
