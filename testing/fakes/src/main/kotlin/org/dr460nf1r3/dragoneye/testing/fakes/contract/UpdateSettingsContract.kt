package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import org.dr460nf1r3.dragoneye.core.update.choose
import org.dr460nf1r3.dragoneye.core.update.seen
import org.junit.Assert.assertEquals
import org.junit.Test

abstract class UpdateSettingsContract : StorageContract() {
    protected abstract val settings: UpdateSettings

    @Test
    fun `the check is off until the user answers`() =
        runTest {
            assertEquals(UpdateState(), settings.state.first())

            assertEquals(Outcome.Success(Unit), settings.update { it.choose(isOn = true) })

            assertEquals(UpdateState().choose(isOn = true), settings.state.first())
        }

    @Test
    fun `two changes at the same time are both kept`() =
        runTest {
            val first = ReleaseVersion(major = 0, minor = 0, patch = 0)
            settings.update { it.seen(first) }

            List(10) { launch { settings.update(::withNextPatch) } }.forEach { it.join() }

            assertEquals(first.copy(patch = 10), settings.state.first().known)
        }

    @Test
    fun `a write that fails is an answer and changes nothing`() =
        runTest {
            settings.update { it.choose(isOn = false) }
            setFull(true)

            assertEquals(Outcome.Failure(StackError.StorageFailed), settings.update { it.choose(isOn = true) })

            assertEquals(UpdateState().choose(isOn = false), settings.state.first())
        }

    private fun withNextPatch(state: UpdateState): UpdateState {
        val known = checkNotNull(state.known)
        return state.seen(known.copy(patch = known.patch + 1))
    }
}
