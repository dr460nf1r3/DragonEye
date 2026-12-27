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
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the fake and the file must have in common. */
abstract class NotificationStoreContract {
    protected abstract val store: NotificationStore

    /** Makes each write fail, or work again, as a full disk does. */
    protected abstract fun setFull(isFull: Boolean)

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

    private companion object {
        val HOME = SAMPLE_PROFILE.id
        val OPEN = NotificationRules(areLockScreenActionsEnabled = true)
        val SAVED = Outcome.Success(Unit)
        val FAILED = Outcome.Failure(StackError.StorageFailed)
    }
}
