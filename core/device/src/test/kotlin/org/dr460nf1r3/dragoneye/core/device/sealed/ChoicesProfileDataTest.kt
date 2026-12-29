package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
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

@RunWith(RobolectricTestRunner::class)
internal class ChoicesProfileDataTest : ProfileDataContract() {
    @get:Rule
    internal val phone = SealedFilesRule()

    override val data by lazy { EncryptedChoiceStore(phone.storage(), phone.logger, owners) }

    override suspend fun write(profile: Profile) = data.write(profile, "node", VariableSelection())

    override suspend fun hasData(profile: Profile): Boolean = data.read(profile, "node") != null

    /** The same user gets the choices back only after a session that ended by itself. */
    @Test
    fun `a sign-out deletes the choices, and the end of a session keeps them`() =
        runTest {
            sessions.setState(SAMPLE_PROFILE.id, signedInAs("dragon"))
            val left =
                listOf(ProfileEnd.SESSION_ENDED, ProfileEnd.SIGNED_OUT).map { end ->
                    write(SAMPLE_PROFILE)
                    data.forget(SAMPLE_PROFILE.id, end)
                    hasData(SAMPLE_PROFILE)
                }

            assertEquals(listOf(true, false), left)
        }
}
