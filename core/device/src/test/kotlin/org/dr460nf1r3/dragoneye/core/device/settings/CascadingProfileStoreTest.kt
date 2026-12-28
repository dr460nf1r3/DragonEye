package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Test

class CascadingProfileStoreTest {
    private val saved = FakeProfileStore(SAMPLE_PROFILE)
    private val urls = mutableListOf<String?>()
    private val data =
        FakeProfileData {
            urls +=
                saved.profiles
                    .first()
                    .singleOrNull()
                    ?.grafanaUrl
        }
    private val profiles = CascadingProfileStore(saved, profileDataOf { setOf(data) })

    /** A widget can save an answer of the old Grafana until the profile has the new one. */
    @Test
    fun `another Grafana deletes the data after the profile changes`() =
        runTest {
            val (first, second, third) = List(3) { "https://grafana$it.example.org" }
            saved.save(SAMPLE_PROFILE.copy(grafanaUrl = first))

            profiles.save(SAMPLE_PROFILE.copy(grafanaUrl = second))
            profiles.update(SAMPLE_PROFILE.id) { it.copy(grafanaUrl = third) }

            assertEquals(listOf<String?>(second, third), urls)
            assertEquals(List(2) { SAMPLE_PROFILE.id to ProfileEnd.MOVED }, data.ends)
        }

    @Test
    fun `a removed profile loses its data after it`() =
        runTest {
            profiles.delete(SAMPLE_PROFILE.id)

            assertEquals(listOf<String?>(null), urls)
            assertEquals(listOf(SAMPLE_PROFILE.id to ProfileEnd.DELETED), data.ends)
        }

    @Test
    fun `a store that cannot delete its data does not keep the profile`() =
        runTest {
            data.isFailing = true

            assertEquals(Outcome.Success(Unit), profiles.delete(SAMPLE_PROFILE.id))

            assertEquals(emptyList<Profile>(), saved.profiles.first())
        }

    @Test
    fun `another name keeps the data with each login method`() =
        runTest {
            val oidc = LoginMethod.Oidc(issuer = "https://auth.lab", clientId = "app")
            listOf(LoginMethod.Password, LoginMethod.ServiceAccount, oidc).forEach { login ->
                saved.save(SAMPLE_PROFILE.copy(login = login))

                profiles.save(SAMPLE_PROFILE.copy(login = login, name = "Renamed"))
                profiles.update(SAMPLE_PROFILE.id) { it.copy(name = "Renamed again") }
            }

            assertEquals(emptyList<Any>(), data.ends)
        }
}
