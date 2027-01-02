package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Instant

class ShownInvestigationsTest {
    private val display = FakeNotificationDisplay()
    private val store = FakeInvestigationStore()
    private var isSignedIn = true
    private val investigations =
        ShownInvestigations(
            store = store,
            shown =
                ShownNotifications(
                    store = FakeNotificationStore(),
                    display = display,
                    profiles = FakeProfileStore(SAMPLE_PROFILE),
                    isSignedIn = { isSignedIn },
                ),
        )
    private val group = NotificationKey("node")
    private val running = InvestigationState.Running(NOW)

    @Before
    fun queue() {
        runTest {
            val work = Investigation(alerts = listOf(alert("Disk")), queuedAt = NOW)
            store.updateState(SAMPLE_PROFILE.id) { it.copy(groups = mapOf(group to work)) }
        }
    }

    @Test
    fun `a state is in the store and in the notification, and waiting has no line`() =
        runTest {
            set(running)
            set(InvestigationState.Waiting)

            assertEquals(listOf(group to running, group to null), display.investigations)
            assertEquals(InvestigationState.Waiting, state())
        }

    @Test
    fun `a full storage does not prevent the line`() =
        runTest {
            store.error = StackError.StorageFailed

            set(running)

            assertEquals(listOf(group to running), display.investigations)
        }

    @Test
    fun `work that is over, that another one replaced or that has another owner changes nothing`() =
        runTest {
            set(running, queuedAt = NOW.minusSeconds(1))
            isSignedIn = false
            set(running)
            isSignedIn = true
            assertEquals(InvestigationState.Waiting, state())

            investigations.remove(SAMPLE_PROFILE, group, NOW)
            set(running)

            assertNull(state())
            assertEquals(emptyList<Any>(), display.investigations)
        }

    private suspend fun set(
        state: InvestigationState,
        queuedAt: Instant = NOW,
    ) = investigations.change(SAMPLE_PROFILE, group, queuedAt) { it.copy(state = state) }

    private suspend fun state() = investigations.investigation(SAMPLE_PROFILE.id, group).first()?.state
}
