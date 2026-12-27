package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeProfileStoreTest {
    private val home = profile("home")
    private val work = profile("work")
    private val store = FakeProfileStore()

    @Test
    fun `the first profile becomes the active one`() =
        runTest {
            store.save(home)
            store.save(work)

            assertEquals(home, store.active.first())
        }

    @Test
    fun `replaces a profile with the same ID`() =
        runTest {
            store.save(home)
            store.save(home.copy(name = "Renamed"))

            assertEquals(listOf("Renamed"), store.profiles.first().map { it.name })
        }

    @Test
    fun `makes another profile active when the active one is deleted`() =
        runTest {
            store.save(home)
            store.save(work)

            store.delete(home.id)
            assertEquals(work, store.active.first())

            store.delete(work.id)
            assertNull(store.active.first())
        }

    private fun profile(name: String) =
        Profile(
            id = ProfileId(name),
            name = name,
            issuer = "https://auth.example.org",
            clientId = "dragoneye",
            grafanaUrl = "https://grafana.example.org",
            prometheusUid = "prometheus",
            alertmanagerUid = null,
            relayUrl = null,
            areUserCertificatesTrusted = false,
        )
}
