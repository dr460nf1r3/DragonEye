package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration

class PollingPlanTest {
    private val profile = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager", relayUrl = null)

    @Test
    fun `only a profile with Alertmanager and without a relay polls`() {
        assertEquals(Duration.ofMinutes(15), periodOf(profile))
        assertNull(periodOf(profile.copy(relayUrl = "https://relay.example.org")))
        assertNull(periodOf(profile.copy(alertmanagerUid = null)))
        assertNull(periodOf(profile, ProfileNotifications(choice = PushChoice.OFF)))
    }

    /** WorkManager refuses nothing and silently waits longer, so the app would show a wrong period. */
    @Test
    fun `the period is never shorter than Android permits`() {
        val minutes = listOf(-1, 0, 14, 15, 60)

        assertEquals(
            listOf(15, 15, 15, 15, 60).map { Duration.ofMinutes(it.toLong()) },
            minutes.map { periodOf(profile, ProfileNotifications(pollingMinutes = it)) },
        )
    }

    private fun periodOf(
        profile: Profile,
        state: ProfileNotifications = ProfileNotifications(),
    ) = profile.pollingPeriod(state)
}
