package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
internal class RecentProfileDataTest : ProfileDataContract() {
    @get:Rule
    internal val phone = SealedFilesRule()

    override val data by lazy { EncryptedRecentStore(phone.storage(), phone.logger, owners) }

    override suspend fun write(profile: Profile) = data.add(profile, RecentDashboard("node", Instant.EPOCH))

    override suspend fun hasData(profile: Profile): Boolean = data.recent(profile).first().isNotEmpty()

    @Test
    fun `only the end of a session keeps the list for the same user`() =
        runTest {
            sessions.setState(SAMPLE_PROFILE.id, signedInAs("dragon"))
            val kept =
                ProfileEnd.entries.filter { end ->
                    write(SAMPLE_PROFILE)
                    data.forget(SAMPLE_PROFILE.id, end)
                    hasData(SAMPLE_PROFILE)
                }

            assertEquals(listOf(ProfileEnd.SESSION_ENDED), kept)
        }
}
