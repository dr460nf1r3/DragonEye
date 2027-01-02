package org.dr460nf1r3.dragoneye.push.notifications

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val VERDICT = "Step in. The database is down."

/** A verdict can come at each moment, also during an action of the user or while Android is slow. */
@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class, shadows = [SlowShadow::class])
class InvestigationMomentTest {
    private val phone = Phone()
    private val disk = firing("Disk", summary = "Disk is full")

    @Before
    fun fire() {
        phone.source.alerts += disk
    }

    @Test
    fun `the result of an action keeps its text, and the verdict is there after the undo`() {
        runBlocking { showDisk() }
        phone.touch("Acknowledge")

        runBlocking { judge() }
        assertEquals("Acknowledged", phone.single.text)
        assertEquals(listOf("Acknowledged", "Disk is full"), phone.single.lines)
        assertEquals(listOf("Undo"), phone.single.actionTitles)
        assertEquals(10_000, phone.single.timeoutAfter)
        assertTrue(phone.single.isTemporary)
        assertTrue(phone.single.isSilent)

        phone.touch("Undo")
        assertEquals(VERDICT, phone.single.text)
        assertEquals("${SAMPLE_PROFILE.id} node investigation", phone.single.contentIntent.target)
    }

    @Test
    fun `a failed action has the verdict that came before it, in bold as before`() {
        runBlocking {
            showDisk()
            judge()
        }
        phone.silences.error = StackError.Forbidden("secret reason")

        phone.touch("Acknowledge")

        assertEquals(listOf("Not acknowledged: Not permitted", VERDICT, "Disk is full"), phone.single.lines)
        assertEquals(listOf("Acknowledge", "Silence 1h", "Open"), phone.single.actionTitles)
    }

    @Test
    fun `a verdict during an action that fails is not lost`() {
        runBlocking { showDisk() }
        phone.actionSource =
            object : AlertSource by phone.source {
                override suspend fun alerts(profile: Profile): Outcome<List<Alert>> {
                    judge()
                    assertEquals("Acknowledging", phone.single.text)
                    return Outcome.Failure(StackError.Unreachable)
                }
            }

        phone.touch("Acknowledge")

        assertEquals(listOf("Not acknowledged: Server not reachable", VERDICT, "Disk is full"), phone.single.lines)
    }

    @Test
    fun `a verdict waits for a notification that Android did not show yet`() =
        runTest {
            lateinit var verdict: Job
            phone.slowly {
                showDisk()
                verdict = launch(start = CoroutineStart.UNDISPATCHED) { judge() }
            }
            verdict.join()

            assertEquals(VERDICT, phone.single.text)
        }

    @Test
    fun `a verdict does not replace the result of an action while Android answers with the alert`() {
        runBlocking { showDisk() }

        phone.slowly {
            phone.touch("Acknowledge")
            runBlocking { judge() }
        }

        assertEquals("Acknowledged", phone.single.text)
    }

    @Test
    fun `a verdict does not bring back what the app or the user just removed`() =
        runTest {
            showDisk()
            phone.slowly {
                phone.display.show(SAMPLE_PROFILE, cancelOf(NODE))
                judge()
            }
            assertTrue(phone.shown.isEmpty())

            showDisk()
            phone.manager.cancel("home/node", 1)
            judge()
            assertFalse("home/node" in phone.manager.activeNotifications.map { it.tag })
        }

    private suspend fun showDisk() = phone.display.show(SAMPLE_PROFILE, planOf(notificationOf(disk)))

    private suspend fun judge() = phone.display.showInvestigation(SAMPLE_PROFILE, NODE, judged())
}
