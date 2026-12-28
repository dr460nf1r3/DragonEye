package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class CascadingProfileStoreTest {
    /** A widget can save an answer of the old Grafana until the profile has the new one. */
    @Test
    fun `another Grafana deletes the data before and after the profile changes`() =
        runTest {
            val saved = FakeProfileStore(SAMPLE_PROFILE)
            val urls = mutableListOf<String>()
            val profiles =
                CascadingProfileStore(
                    saved,
                    contents = emptySet(),
                    forgetGrafana = { profile ->
                        urls +=
                            saved.profiles
                                .first()
                                .single { it.id == profile }
                                .grafanaUrl
                    },
                )

            profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = "https://other.example.org"))

            assertEquals(listOf(SAMPLE_PROFILE.grafanaUrl, "https://other.example.org"), urls)
        }
}
