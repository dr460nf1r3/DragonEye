package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class RefreshAfterActionTest {
    private val queue = FakeRefreshQueue()
    private val disk = setOf(Fingerprint("disk"))

    @Test
    fun `only a result that changed nothing needs no refresh`() {
        val changed =
            listOf(
                ActionResult.Done(SilenceId("silence")),
                ActionResult.Extended(end = NOW, before = NOW),
                ActionResult.Ended(before = NOW),
                ActionResult.SilenceOver,
                ActionResult.NothingToDo(),
                ActionResult.TakenBack,
            )
        val same = listOf(ActionResult.OpenApp, ActionResult.Failed(StackError.Unreachable))

        assertEquals(changed, (changed + same).filter { it.isRefreshNeeded })
    }

    @Test
    fun `an alert is new only after the end of its silence`() =
        runTest {
            queue.refreshAfterAction(SAMPLE_PROFILE.id, disk, isUndo = false)
            queue.refreshAfterAction(SAMPLE_PROFILE.id, disk, isUndo = true)

            val scopes = listOf(RefreshScope.Alerts(emptySet()), RefreshScope.Alerts(disk))
            assertEquals(scopes.map { SAMPLE_PROFILE.id to it }, queue.refreshes)
        }
}
