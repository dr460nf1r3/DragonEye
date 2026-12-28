package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class SilencePlanTest {
    private val soon = silence("soon", end = inMinutes(10))

    @Test
    fun `shows a silence from the lead time until its end`() {
        val silences =
            listOf(
                silence("over", end = NOW),
                soon,
                silence("edge", end = inMinutes(15)),
                silence("later", end = inMinutes(16)),
            )

        val plan = plan(silences)

        assertEquals(listOf("soon", "edge"), plan.names())
        assertEquals(mapOf(soon.id to soon.end, SilenceId("edge") to inMinutes(15)), plan.shown)
    }

    @Test
    fun `an expired silence is over, also before its end`() {
        assertEquals(emptyList<String>(), plan(listOf(soon.copy(state = SilenceState.EXPIRED))).names())
    }

    /** The user just created it and knows the end. */
    @Test
    fun `a silence that is not longer than the lead time gives no notification and no wake-up`() {
        val short = silence("short", start = NOW, end = inMinutes(15))
        val planned = short.copy(start = inMinutes(5), end = inMinutes(20), state = SilenceState.PENDING)

        val plans = listOf(short, planned).map { plan(listOf(it)) }

        assertEquals(listOf(emptyList<String>(), emptyList()), plans.map { it.names() })
        assertEquals(listOf(null, null), plans.map { it.next })
        assertEquals(listOf("long"), plan(listOf(short.copy(id = SilenceId("long"), start = inMinutes(-1)))).names())
    }

    @Test
    fun `only a new silence is news, and a notification that the user removed stays away`() {
        val first = plan(listOf(soon))
        assertEquals(false, first.show.single().isUpdateOnly)

        assertEquals(emptyList<String>(), plan(listOf(soon), shown = first.shown).names())
    }

    @Test
    fun `another end within the lead time only corrects the notification`() {
        val plan = plan(listOf(soon.copy(end = inMinutes(12))), shown = mapOf(soon.id to soon.end))

        assertEquals(true, plan.show.single().isUpdateOnly)
        assertEquals(Delivery.SILENT, plan.show.single().delivery)
        assertEquals(mapOf(soon.id to inMinutes(12)), plan.shown)
        assertEquals(emptySet<SilenceId>(), plan.cancel)
    }

    @Test
    fun `an extended, an expired and an ended silence lose their notification`() {
        val extended = soon.copy(end = inMinutes(70))
        val shown = mapOf(soon.id to soon.end, SilenceId("expired") to inMinutes(5), SilenceId("gone") to NOW)

        val plan = plan(listOf(extended, silence("expired", end = NOW, state = SilenceState.EXPIRED)), shown = shown)

        assertEquals(shown.keys, plan.cancel)
        assertEquals(emptyMap<SilenceId, Instant>(), plan.shown)
        assertEquals("it comes again before the new end", inMinutes(55), plan.next)
    }

    @Test
    fun `wakes up for the silence that is next, also for one that did not start`() {
        val silences =
            listOf(
                soon,
                silence("evening", end = inMinutes(300)),
                silence(id = "noon", start = inMinutes(10), end = inMinutes(100), state = SilenceState.PENDING),
                silence("expired", end = inMinutes(40), state = SilenceState.EXPIRED),
            )

        assertEquals(inMinutes(85), plan(silences).next)
        assertNull(plan(listOf(soon)).next)
    }

    private fun plan(
        silences: List<Silence>,
        shown: Map<SilenceId, Instant> = emptyMap(),
    ) = planSilences(
        silences = silences,
        shown = shown,
        lead = Duration.ofMinutes(15),
        now = NOW,
        delivery = Delivery.SOUND,
    )

    private fun SilencePlan.names() = show.map { it.silence.id.value }
}

private fun inMinutes(minutes: Long) = NOW + Duration.ofMinutes(minutes)
