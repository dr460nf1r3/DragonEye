package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

abstract class NotificationStoreContract : StorageContract() {
    protected abstract val store: NotificationStore

    /** The profiles that the [store] knows. */
    protected val profiles = FakeProfileStore(SAMPLE_PROFILE, SAMPLE_PROFILE.copy(id = ProfileId("work")))

    @Test
    fun `a new store has the defaults, and each profile has its own state`() =
        runTest {
            assertEquals(NotificationRules(), store.rules.first())

            assertEquals(SAVED, store.updateState(HOME) { it.copy(pollingMinutes = 30) })

            assertEquals(ProfileNotifications(pollingMinutes = 30), store.state(HOME).first())
            assertEquals(ProfileNotifications(), store.state(ProfileId("work")).first())
        }

    @Test
    fun `two changes at the same time are both kept`() =
        runTest {
            List(10) { number ->
                launch { store.updateState(HOME) { it.copy(receivers = it.receivers + "$number") } }
            }.forEach { it.join() }

            val state = store.state(HOME).first()
            assertEquals(10, state.receivers.size)
        }

    @Test
    fun `a write that fails is an answer and changes nothing`() =
        runTest {
            store.updateState(HOME) { it.copy(pollingMinutes = 30) }
            setFull(true)

            assertEquals(FAILED, store.updateState(HOME) { it.copy(pollingMinutes = 60) })
            assertEquals(FAILED, store.updateRules { OPEN })
            assertEquals(ProfileNotifications(pollingMinutes = 30), store.state(HOME).first())
            assertEquals(NotificationRules(), store.rules.first())

            setFull(false)
            assertEquals(SAVED, store.updateRules { OPEN })
            assertEquals(OPEN, store.rules.first())
        }

    /** A registration or a refresh can still run when the user deletes the profile. */
    @Test
    fun `a write for a deleted profile is refused and leaves nothing`() =
        runTest {
            profiles.delete(HOME)

            assertEquals(FAILED, store.updateState(HOME) { it.copy(pollingMinutes = 60) })
            assertEquals(ProfileNotifications(), store.state(HOME).first())
            assertEquals(SAVED, store.updateState(ProfileId("work")) { it.copy(pollingMinutes = 60) })
        }

    private companion object {
        val HOME = SAMPLE_PROFILE.id
        val OPEN = NotificationRules(areLockScreenActionsEnabled = true)
        val SAVED = Outcome.Success(Unit)
        val FAILED = Outcome.Failure(StackError.StorageFailed)
    }
}
