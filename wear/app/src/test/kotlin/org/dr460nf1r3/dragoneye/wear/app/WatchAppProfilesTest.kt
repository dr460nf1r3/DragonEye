package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val DISK = "DiskFull"
private const val QUEUE = "QueueLong"
private const val PART = 73
private val HOME = SAMPLE_WATCH_ALERTS
private val WORK = HOME.copy(profile = ProfileId("work"), name = "Work", isActive = false)
private val QUEUE_TARGET = PhoneTarget(WORK.profile, SAMPLE_WATCH_ALERT.fingerprint)

/** The way of a user through the app with several profiles. The display is so high that it has the whole list. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w227dp-h1000dp-round-watch")
class WatchAppProfilesTest : WatchAppUser() {
    // The same fingerprint as the alert of the other profile, for example of two servers with the same rules.
    private val work = WORK.with(listOf(SAMPLE_WATCH_ALERT.copy(name = QUEUE, summary = "The queue of mail-1 is long")))

    @Test
    fun `an alert opens and changes its own profile, also if another one has its fingerprint`() {
        show(PhoneData.Alerts(listOf(HOME, work)))
        shows(DISK)
        tap(QUEUE)
        shows("The queue of mail-1 is long")

        tap("Acknowledge")
        val act = phone.requests.single() as WatchRequest.Act
        assertEquals(QUEUE_TARGET, PhoneTarget(act.profile, act.alert))
        answer(WatchAnswer.NotWritten)
        tap("Close")
        tap("Open on phone")
        assertEquals(listOf(QUEUE_TARGET), phone.opened)
    }

    @Test
    fun `one profile fails, says why, and the others get new alerts`() {
        show(PhoneData.Alerts(listOf(HOME, work)))
        tap("Refresh")
        assertEquals(WatchRequest.Refresh(), phone.requests.single())

        val failed = work.copy(reading = work.reading.copy(problem = ReadProblem.SIGNED_OUT))
        val new = HOME.with(listOf(SAMPLE_WATCH_ALERT.copy(name = "CpuHot"))).readLater(seconds = 60)
        show(PhoneData.Alerts(listOf(new, failed)))
        answer(WatchAnswer.Failed(ReadProblem.SIGNED_OUT))

        shows("CpuHot")
        shows(QUEUE)
        compose.onNode(isHeading() and hasText("Work") and hasText("Signed out")).assertExists()
        compose
            .onNode(hasText("Refresh") and SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
            .assertExists()
    }

    @Test
    fun `a phone out of reach is one failure and not one of each profile`() {
        show(PhoneData.Alerts(listOf(HOME, work)))
        tap("Refresh")
        reply(PhoneReply.NoPhone)

        shows("No phone")
        shows(DISK)
        shows(QUEUE)
    }

    @Test
    fun `TalkBack reads the name of a profile with the age of its data as a heading`() {
        show(PhoneData.Alerts(listOf(HOME, work)))

        compose.onNode(isHeading() and hasText("Home") and hasText("As of", substring = true)).assertExists()
        announces("Work")
    }

    @Test
    fun `an item that is missing has a group without the name of a profile`() {
        show(PhoneData.Alerts(listOf(work), isComplete = false))

        compose.onNode(hasText("Another profile") and hasText("Alerts not fetched")).assertExists()
        shows("Work")
        shows(QUEUE)
    }

    @Test
    fun `the rest of the alerts is in the profile that does not have all`() {
        val last = work.reading.last!!
        val details = last.value.details!!.copy(total = PART)
        val part = work.copy(reading = work.reading.copy(last = last.copy(value = last.value.copy(details = details))))
        show(PhoneData.Alerts(listOf(HOME, part)))

        shows("Shows 1 of 73")
        tap("Open on phone")
        assertEquals(listOf(PhoneTarget(WORK.profile, alert = null)), phone.opened)
    }

    @Test
    fun `the app lock hides all names, and its reason is there one time`() {
        val locked = listOf(HOME, work).map { it.with(alerts = null).copy(name = null, isAppLocked = true) }
        show(PhoneData.Alerts(locked))

        listOf("Home", "Work", DISK, QUEUE).forEach(::hides)
        shows("Profile 1")
        shows("Profile 2")
        shows("The app lock of the phone is on.")
        tap("Open on phone")
        assertEquals(null, phone.opened.single().alert)
    }

    /** The number is a name for the user, so the worst alert must not change it. */
    @Test
    fun `the number of a profile stays when another one becomes the first of the list`() {
        val none = WatchContent(counts = emptyMap(), details = null)
        val last = HOME.reading.last!!
        val quiet = HOME.copy(name = null, reading = HOME.reading.copy(last = last.copy(value = none)))
        show(PhoneData.Alerts(listOf(quiet, work.with(alerts = null).copy(name = null))))

        assertTrue(topOf("Profile 2") < topOf("Profile 1"))
    }

    @Test
    fun `the dimmed display adds the alerts of all profiles and doubts them if one is signed out`() {
        val club = WORK.copy(profile = ProfileId("club"), name = "Club")
        val signedOut = club.copy(reading = club.reading.copy(last = null, problem = ReadProblem.SIGNED_OUT))
        show(PhoneData.Alerts(listOf(HOME, work, signedOut)))
        ambient.dim()

        shows("Critical: 2")
        shows("Signed out")
        listOf(DISK, QUEUE, "Home", "Work", "Club").forEach(::hides)
    }

    private fun topOf(name: String): Float {
        val node = compose.onNode(hasText(name)).fetchSemanticsNode()
        return node.boundsInRoot.top
    }
}
