package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.ProfileInvestigations
import org.dr460nf1r3.dragoneye.testing.fakes.contract.InvestigationStoreContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
internal class FileInvestigationStoreTest : InvestigationStoreContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    private val user = SignedInUser(home, work)
    override val store by lazy { open() }

    override fun breakWrites() = check(phone.blockWrites(FILE))

    override fun repairWrites() = check(phone.permitWrites(FILE))

    /** WorkManager starts the work again in the next process. */
    @Test
    fun `the next process has each state, and nobody can read them in the file`() =
        runTest {
            val running = InvestigationState.Running(Instant.EPOCH)
            val states = listOf(INVESTIGATION.state, InvestigationState.Waiting, running)
            val groups =
                states.associate { state -> NotificationKey("$state") to INVESTIGATION.copy(state = state) }
            val all = ProfileInvestigations(groups, starts = listOf(Instant.EPOCH))
            store.updateState(home) { all }
            val secrets = listOf("DiskFull", "web-1", "The disk is full", "dragon")
            assertTrue(phone.content().none { file -> secrets.any { it in file } })
            phone.restart()

            assertEquals(all, open().state(home).first())
        }

    @Test
    fun `each end deletes the investigations of its profile`() =
        runTest {
            add(work, "other")
            ProfileEnd.entries.forEach { end ->
                add(home, "node")
                assertEquals("$end", Outcome.Success(Unit), store.forget(home, end))
                assertEquals("$end", ProfileInvestigations(), store.state(home).first())
            }
            assertEquals(listOf("other"), entries(work).first())
        }

    /** An attempt can still run when the user leaves. */
    @Test
    fun `another user sees nothing of the one before, and nobody writes without a session`() =
        runTest {
            add(home, "node")

            user.name.value = "kim"
            assertEquals(emptyList<String>(), entries(home).first())
            user.name.value = null
            assertEquals(Outcome.Failure(StackError.SignedOut), add(home, "web"))
            assertEquals(emptyList<String>(), entries(home).first())
        }

    private fun open() = FileInvestigationStore(phone.storage(), phone.logger, user.owners)

    private companion object {
        const val FILE = "investigations"
    }
}
