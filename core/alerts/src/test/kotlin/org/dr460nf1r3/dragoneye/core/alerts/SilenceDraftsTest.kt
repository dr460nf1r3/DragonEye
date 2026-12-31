package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class SilenceDraftsTest {
    private val drafts = SilenceDrafts(CLOCK)
    private val first = alert("alertname" to "Down", "job" to "node", "instance" to "a")
    private val second = alert("alertname" to "Down", "job" to "node", "instance" to "b")

    @Test
    fun `acknowledges one alert for 30 minutes in the name of the user`() {
        val draft = drafts.acknowledge(only(first), creator = "Dragon", rules = SilenceRules())

        val expected =
            SilenceDraft(
                matchers =
                    listOf(
                        "alertname" equalTo "Down",
                        "job" equalTo "node",
                        "instance" equalTo "a",
                    ),
                end = NOW + Duration.ofMinutes(30),
                creator = "Dragon",
                comment = "ACK! Acknowledged with DragonEye",
            )
        assertEquals(expected, draft)
        assertNull("The server decides when it starts", draft?.start)
    }

    @Test
    fun `the profile decides how long an acknowledgement is`() {
        val rules = SilenceRules(acknowledgementMinutes = 90)

        val draft = drafts.acknowledge(only(first), creator = "Dragon", rules = rules)

        assertEquals(NOW + Duration.ofMinutes(90), draft?.end)
    }

    @Test
    fun `an acknowledgement keeps the note of the user`() {
        val draft =
            drafts.acknowledge(
                target = only(first),
                creator = "Dragon",
                rules = SilenceRules(),
                note = " Disk is on the way ",
            )

        assertEquals("ACK! Disk is on the way", draft?.comment)
    }

    @Test
    fun `finds the acknowledgements of other tools`() {
        val end = NOW + Duration.ofMinutes(5)
        val comments = listOf("ACK! This alert was acknowledged using karma on now", "Maintenance", "No ACK! here")

        val found =
            comments.map {
                silence(state = SilenceState.ACTIVE, start = NOW, end = end, comment = it).isAcknowledgement
            }

        assertEquals(listOf(true, false, false), found)
    }

    /** A new alert of the group with another severity must still notify. */
    @Test
    fun `silences a group with the labels that its alerts share`() {
        val end = NOW + SilencePeriod.FOUR_HOURS.duration

        val draft = drafts.silence(target = only(first, second), end = end, creator = "Dragon", comment = "Work")

        assertEquals(listOf("alertname" equalTo "Down", "job" equalTo "node"), draft?.matchers)
        assertEquals(end, draft?.end)
        assertTrue(listOf(first, second).all { draft?.matches(it) == true })
        assertFalse(draft?.matches(alert("alertname" to "Down", "job" to "web")) == true)
    }

    @Test
    fun `gives no draft for alerts that share no label`() {
        assertNull(
            drafts.acknowledge(only(first, alert("alertname" to "Up")), creator = "Dragon", rules = SilenceRules()),
        )
        assertNull(drafts.acknowledge(only(), creator = "Dragon", rules = SilenceRules()))
    }

    @Test
    fun `extends an active silence from its end and keeps what it has`() {
        val active = silence(SilenceState.ACTIVE, start = NOW.minusSeconds(60), end = NOW.plusSeconds(60))

        val draft = drafts.extend(active, by = SilencePeriod.ONE_HOUR.duration)

        assertEquals(active.toDraft().copy(end = NOW.plusSeconds(3660)), draft)
        assertEquals(active.id, draft.id)
        assertEquals(active.start, draft.start)
        assertEquals(active.annotations, draft.annotations)
    }

    /** The silence can end between the last refresh and the tap. */
    @Test
    fun `extends an ended silence as a new one from now`() {
        val end = NOW.minusSeconds(60)
        val states = listOf(SilenceState.EXPIRED, SilenceState.ACTIVE)

        states.forEach { state ->
            val draft =
                drafts.extend(silence(state, start = NOW.minusSeconds(120), end = end), by = Duration.ofHours(1))

            assertNull(draft.id)
            assertNull(draft.start)
            assertEquals(NOW + Duration.ofHours(1), draft.end)
        }
    }

    private fun only(vararg alerts: Alert) = SilenceTarget(alerts.toList(), firing = alerts.toList())
}
