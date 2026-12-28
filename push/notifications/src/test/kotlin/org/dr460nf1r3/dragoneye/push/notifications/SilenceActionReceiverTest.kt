package org.dr460nf1r3.dragoneye.push.notifications

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.SilencePlan
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(application = PhoneApplication::class)
class SilenceActionReceiverTest {
    private val phone = Phone()

    @Before
    fun showSilence() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        phone.silences.silences += MAINTENANCE
        show(silencePlanOf())
    }

    @Test
    fun `extends by one hour and says until when`() {
        phone.touch("Extend 1 hour")

        assertEquals(SILENCE_END + Duration.ofHours(1), silence().end)
        assertEquals("Silence extended", phone.single.title)
        assertTrue(
            phone.single.text.orEmpty(),
            "Silenced until .*7:10.*".toRegex().matches(phone.single.text.orEmpty()),
        )
        assertNull("The old end is not true any more", phone.single.countdownEnd)
        assertEquals(listOf("Undo"), phone.single.actionTitles)
        assertEquals(10_000, phone.single.timeoutAfter)
        assertTrue(phone.single.isSilent)
        assertEquals(listOf(SAMPLE_PROFILE.id), phone.queue.silences)
    }

    @Test
    fun `extends by four hours`() {
        phone.touch("Extend 4 hours")

        assertEquals(SILENCE_END + Duration.ofHours(4), silence().end)
    }

    @Test
    fun `the undo of an extension brings back the end and the countdown`() {
        phone.touch("Extend 1 hour")

        phone.touch("Undo")

        assertEquals(SILENCE_END, silence().end)
        assertEquals("Silence ends soon", phone.single.title)
        assertEquals(SILENCE_END, phone.single.countdownEnd)
        assertEquals(Duration.ofMinutes(10).toMillis(), phone.single.timeoutAfter)
        assertEquals(listOf("Extend 1 hour", "Extend 4 hours", "End now"), phone.single.actionTitles)
    }

    @Test
    fun `ends the silence, and the undo makes it again`() {
        phone.touch("End now")
        assertEquals(SilenceState.EXPIRED, silence().state)
        assertEquals("Silence ended", phone.single.title)
        assertEquals("Alertmanager sends its alerts again if they still fire", phone.single.text)
        assertNull(phone.single.countdownEnd)

        phone.touch("Undo")

        assertEquals(SILENCE_END, silence().end)
        assertEquals(SilenceState.ACTIVE, silence().state)
        assertTrue("The refresh shows the copy", phone.shown.isEmpty())
        assertEquals(2, phone.queue.silences.size)
    }

    @Test
    fun `the refresh after an action does not take the undo away`() {
        phone.touch("Extend 1 hour")

        show(SILENCE_IS_OVER)

        assertEquals("Silence extended", phone.single.title)
    }

    @Test
    fun `a Viewer reads why nothing changed, and the countdown goes on`() {
        phone.silences.silences.clear()
        phone.silences.silences += MAINTENANCE
        phone.silences.error = StackError.Forbidden("secret reason")

        phone.touch("Extend 1 hour")
        assertEquals("Not extended: Not permitted", phone.single.text)
        phone.touch("End now")
        assertEquals("Not ended: Not permitted", phone.single.text)
        assertEquals(SILENCE_END, phone.single.countdownEnd)
        assertEquals(3, phone.single.actionTitles.size)
        assertEquals(emptyList<Any>(), phone.queue.silences)

        phone.silences.error = null
        phone.touch("Extend 1 hour")
        assertEquals("Silence extended", phone.single.title)
    }

    @Test
    fun `the notification of a failure goes at the end of the silence`() {
        phone.now = SILENCE_END - Duration.ofMinutes(4)
        phone.silences.error = StackError.Unreachable

        phone.touch("Extend 1 hour")

        assertEquals("Not extended: Server not reachable", phone.single.text)
        assertEquals(Duration.ofMinutes(4).toMillis(), phone.single.timeoutAfter)
    }

    @Test
    fun `an extension over many alerts is confirmed in the app`() {
        phone.source.alerts += List(11) { firing("A$it") }

        phone.touch("Extend 1 hour")

        assertEquals("Nothing is changed. Open the app to confirm it.", phone.single.text)
        assertEquals(phone.single.contentIntent, phone.single.action("Open").actionIntent)
        assertEquals(SILENCE_END, silence().end)
    }

    @Test
    fun `says that the silence was over before the touch`() {
        phone.silences.silences.replaceAll { it.copy(state = SilenceState.EXPIRED) }

        phone.touch("Extend 1 hour")

        assertEquals("Silence ended", phone.single.title)
        assertEquals(
            "It was over before your touch. Open the app to silence the alerts again.",
            phone.single.text,
        )
        assertEquals(0, phone.single.timeoutAfter)
        assertTrue(phone.silences.saved.isEmpty())
    }

    @Test
    fun `does not say that it worked when no answer comes`() {
        phone.actionSource =
            object : AlertSource by phone.source {
                override suspend fun alerts(profile: Profile): Outcome<List<Alert>> = awaitCancellation()
            }
        phone.touch("Extend 1 hour")
        assertEquals("Extending the silence", phone.single.text)

        phone.pass(Duration.ofSeconds(9))

        assertEquals(
            "No answer, so the result is not known. Open the app to check the silences.",
            phone.single.text,
        )
        assertEquals(listOf("Open"), phone.single.actionTitles)
        assertEquals("It corrects the notification", 1, phone.queue.silences.size)
    }

    @Test
    fun `a lost answer offers no second extension or end, because the first one can be saved`() {
        phone.silences.areAnswersLost = true

        listOf("Extend 1 hour", "Extend 4 hours", "End now").forEach { action ->
            show(SILENCE_IS_OVER)
            show(silencePlanOf())
            phone.queue.silences.clear()

            phone.touch(action)

            val text = "No answer, so the result is not known. Open the app to check the silences."
            assertEquals(text, phone.single.text)
            assertEquals(listOf("Open"), phone.single.actionTitles)
            assertEquals("It corrects the notification", 1, phone.queue.silences.size)
        }
    }

    @Test
    fun `the locked phone changes nothing without the permission of the user`() {
        phone.setLocked(true)
        phone.touch("End now")
        assertEquals(SilenceState.ACTIVE, silence().state)
        assertEquals("Unlock the phone and try again", phone.single.text)

        phone.setLocked(false)
        phone.touch("End now")
        assertEquals("Silence ended", phone.single.title)
    }

    @Test
    fun `a double touch extends only once`() {
        val action = phone.single.action("Extend 1 hour").actionIntent

        repeat(2) { action.send() }
        phone.idle()

        assertEquals(SILENCE_END + Duration.ofHours(1), silence().end)
    }

    @Test
    @Config(shadows = [LiveUpdateShadow::class])
    fun `the result of a Live Update is a usual notification`() {
        show(silencePlanOf())
        assertTrue(phone.single.isOngoing)

        phone.touch("Extend 1 hour")

        assertFalse(phone.single.isOngoing)
    }

    private fun silence(): Silence = phone.silences.silences.last()

    private fun show(plan: SilencePlan) = runBlocking { phone.display.showSilences(SAMPLE_PROFILE, plan) }
}
