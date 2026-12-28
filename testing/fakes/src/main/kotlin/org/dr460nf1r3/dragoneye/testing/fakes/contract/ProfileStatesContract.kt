package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStates
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

abstract class ProfileStatesContract<T>(
    private val default: T,
    private val changed: T,
) : StorageContract() {
    protected abstract val store: ProfileStates<T>

    /** The profiles that the [store] knows. */
    protected val profiles = FakeProfileStore(SAMPLE_PROFILE, SAMPLE_PROFILE.copy(id = ProfileId("work")))

    /** A registration or a refresh can still run when the user deletes the profile. */
    @Test
    fun `a write for a deleted profile is refused and leaves nothing`() =
        runTest {
            val home = SAMPLE_PROFILE.id
            profiles.delete(home)

            assertEquals(FAILED, store.updateState(home) { changed })
            assertEquals(default, store.state(home).first())
            assertEquals(Outcome.Success(Unit), store.updateState(ProfileId("work")) { changed })
        }
}
