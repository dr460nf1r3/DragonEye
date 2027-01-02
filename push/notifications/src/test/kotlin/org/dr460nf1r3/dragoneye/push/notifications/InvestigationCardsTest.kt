package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.graphics.Typeface
import android.text.Spanned
import android.text.style.StyleSpan
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.Verdict.Advice
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val ALERTS = "${SAMPLE_PROFILE.id} {job=node}"
private val INVESTIGATION = "${SAMPLE_PROFILE.id} node investigation"

/** What the user reads in the notification of an alert that the assistant investigates. */
@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class)
class InvestigationCardsTest {
    private val phone = Phone()
    private val display = phone.display
    private val disk = firing("Disk", summary = "Disk is full")
    private val Notification.targets get() = listOf(contentIntent.target, action("Open").actionIntent.target)

    @Test
    fun `the run is below the alert, which stays in the closed notification`() =
        runTest {
            showDisk()
            update(RUNNING)

            assertEquals("Disk is full", phone.single.text)
            assertEquals(listOf("Disk is full", "Investigating"), phone.single.lines)
        }

    @Test
    fun `the verdict is the first line, and only its word is bold`() =
        runTest {
            showDisk()
            update(RUNNING)
            update(judged())

            assertEquals("Step in. The database is down.", phone.single.text)
            assertEquals(listOf("Step in. The database is down.", "Disk is full"), phone.single.lines)
            assertEquals(listOf("Step in."), phone.single.boldTexts(Notification.EXTRA_TEXT))
            assertEquals(listOf("Step in."), phone.single.boldTexts(Notification.EXTRA_BIG_TEXT))
        }

    @Test
    fun `a verdict without a reason is still readable`() =
        runTest {
            val texts =
                Advice.entries.associateWith { advice ->
                    show(judged(advice, reason = null))
                    phone.single.text
                }

            val expected =
                mapOf(
                    Advice.STEP_IN to "Step in.",
                    Advice.CAN_BE_SILENCED to "Can be silenced.",
                    Advice.NOT_CLEAR to "Not clear. The model gave no clear answer.",
                )
            assertEquals(expected, texts)
        }

    @Test
    fun `a failure leaves the alert as it was and adds its reason at the end`() =
        runTest {
            showDisk()
            update(RUNNING)
            update(InvestigationState.Failed(InvestigationProblem.UNREACHABLE))

            assertEquals("Disk is full", phone.single.text)
            val reason = "Not investigated: the model server does not answer"
            assertEquals(listOf("Disk is full", reason), phone.single.lines)
        }

    @Test
    fun `each problem has its own words`() =
        runTest {
            val texts =
                InvestigationProblem.entries.map { problem ->
                    show(InvestigationState.Failed(problem))
                    phone.single.lines.last()
                }

            assertEquals(texts.size, texts.toSet().size)
        }

    @Test
    fun `a text without a summary has no empty line`() =
        runTest {
            display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Disk"), investigation = RUNNING)))
            assertEquals(listOf("Investigating"), phone.single.lines)
            assertEquals("Investigating", phone.single.text)

            update(judged())
            assertEquals(listOf("Step in. The database is down."), phone.single.lines)
        }

    @Test
    fun `work that waits or ended shows nothing`() =
        runTest {
            listOf(InvestigationState.Waiting, null).forEach { state ->
                show(RUNNING)
                update(state)
                assertEquals(listOf("Disk is full"), phone.single.lines)
                assertEquals(listOf(ALERTS, ALERTS), phone.single.targets)
            }
        }

    @Test
    fun `a touch opens the investigation if there is a verdict or a run`() =
        runTest {
            showDisk()
            val failed = InvestigationState.Failed(InvestigationProblem.TOOK_TOO_LONG)
            val targets =
                listOf(RUNNING, judged(), failed).map { state ->
                    update(state)
                    phone.single.targets
                }

            assertEquals(listOf(INVESTIGATION, INVESTIGATION, ALERTS).map { listOf(it, it) }, targets)
        }

    /** The refresh that follows the change must not change the words again. */
    @Test
    fun `a refresh draws the same as the change before it`() =
        runTest {
            val failed = InvestigationState.Failed(InvestigationProblem.REFUSED)
            listOf(RUNNING, judged(), failed, InvestigationState.Waiting).forEach { state ->
                showDisk()
                update(state)
                val changed = phone.single.content()
                show(state)
                assertEquals(phone.single.content(), changed)
            }
        }

    @Test
    fun `the change makes no sound and keeps the rest of the notification`() =
        runTest {
            showDisk()
            val before = phone.single
            assertFalse(before.isSilent)

            update(judged())

            val after = phone.single
            assertTrue(after.isSilent)
            assertEquals(before.fixedParts(), after.fixedParts())
            val writes = { card: Notification -> card.actions.take(2).map { it.actionIntent } }
            assertEquals(writes(before), writes(after))
            assertEquals(1, phone.bundles.size)
        }

    @Test
    fun `a new alert makes a sound after a verdict`() =
        runTest {
            showDisk()
            update(judged())

            showDisk()

            assertFalse(phone.single.isSilent)
            assertEquals(0, phone.single.flags and Notification.FLAG_ONLY_ALERT_ONCE)
        }

    @Test
    fun `the lock screen shows the word of the verdict and not its reason`() =
        runTest {
            showDisk()
            val public =
                listOf(RUNNING, judged(), null).map { state ->
                    update(state)
                    phone.single.publicVersion
                }

            assertEquals(
                listOf("1 critical alert", "1 critical alert · Step in", "1 critical alert"),
                public.map { it.text },
            )
            assertEquals(List(3) { "Alerts fire" }, public.map { it.title })
            val secrets = listOf("Disk", "database", "secret-host", "Home")
            val contents = public.joinToString { it.extras.toString() }
            assertEquals(emptyList<String>(), secrets.filter { it in contents })
        }

    @Test
    fun `a notification that the user removed does not come back`() =
        runTest {
            update(judged())
            assertTrue(phone.shown.isEmpty())

            showDisk()
            phone.timeOut("home/node")
            update(judged())
            assertTrue(phone.shown.isEmpty())
        }

    @Test
    fun `only the group of the investigation changes`() =
        runTest {
            showDisk()
            display.show(SAMPLE_PROFILE, planOf(notificationOf(firing("Web"), key = NotificationKey("web"))))
            display.show(OFFICE, planOf(notificationOf(disk)))

            update(judged())

            val changed = phone.shown.filterValues { it.text.orEmpty().startsWith("Step in") }
            assertEquals(setOf("home/node"), changed.keys)
        }

    private suspend fun showDisk() = show(null)

    private suspend fun show(state: InvestigationState?) =
        display.show(SAMPLE_PROFILE, planOf(notificationOf(disk, investigation = state)))

    private suspend fun update(state: InvestigationState?) = display.showInvestigation(SAMPLE_PROFILE, NODE, state)

    private fun Notification.content() = listOf(text, lines, targets, publicVersion.text, actionTitles)

    private fun Notification.fixedParts() =
        listOf(title, subText, `when`, channelId, group, color, visibility, isAutoCancel, deleteIntent, actionTitles)

    private fun Notification.boldTexts(key: String): List<String> {
        val text = checkNotNull(extras.getCharSequence(key)) as Spanned
        return text
            .getSpans(0, text.length, StyleSpan::class.java)
            .filter { it.style == Typeface.BOLD }
            .map { "$text".substring(text.getSpanStart(it)..<text.getSpanEnd(it)) }
    }
}
