package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SilenceExclusionTest {
    private val drafts = SilenceDrafts(CLOCK)
    private val down = arrayOf("alertname" to "Down", "job" to "node")
    private val alert = alert(*down)
    private val other = alert("alertname" to "Up", "job" to "node", "zone" to "a")

    @Test
    fun `leaves out an alert that has the same labels and one more`() {
        val wider = alert(*down, "zone" to "a")

        val draft = draftFor(wider)

        assertTrue(draft.matches(alert))
        assertFalse(draft.matches(wider))
        assertEquals(listOf("zone"), draft.excluded())
        assertEquals(emptySet<SilenceProblem>(), draft.problemsAt(NOW))
    }

    @Test
    fun `an alert that is selected too stays in, also if its state changed since then`() {
        val wider = alert(*down, "zone" to "a")

        val draft = draftFor(wider.copy(state = AlertState.SILENCED), selected = listOf(alert, wider))

        assertEquals(emptyList<String>(), draft.excluded())
    }

    @Test
    fun `an alert that does not match needs no matcher`() {
        assertEquals(emptyList<String>(), draftFor(other).excluded())
    }

    @Test
    fun `one label leaves out several alerts, in each order of the alerts`() {
        val wider =
            listOf(
                alert(*down, "disk" to "sda", "zone" to "a"),
                alert(*down, "zone" to "b", "pod" to "x"),
                alert(*down, "zone" to "c", state = AlertState.SILENCED),
                alert(*down, "rack" to "1", "fan" to "2", state = AlertState.INHIBITED),
            )

        listOf(wider, wider.reversed()).forEach { firing ->
            val draft = draftFor(*firing.toTypedArray())
            assertEquals(listOf("zone", "fan"), draft.excluded())
            assertEquals(listOf(alert), (firing + alert).filter(draft::matches))
        }
    }

    @Test
    fun `a label that the later ones make needless is not in the silence`() {
        val wider =
            listOf(listOf("a", "b"), listOf("a", "c"), listOf("b"), listOf("c")).map { names ->
                alert(*down, *names.map { it to "x" }.toTypedArray())
            }

        assertEquals(listOf("b", "c"), draftFor(*wider.toTypedArray()).excluded())
    }

    @Test
    fun `an extension keeps what the silence leaves out`() {
        val draft = draftFor(alert(*down, "zone" to "a"))
        val saved = silence(SilenceState.ACTIVE, start = NOW, end = NOW.plusSeconds(60)).copy(matchers = draft.matchers)

        val extended = drafts.extend(saved, by = SilencePeriod.ONE_HOUR.duration)

        assertEquals(draft.matchers, extended.matchers)
    }

    @Test
    fun `an acknowledgement leaves out the same alerts and is still one`() {
        val target = SilenceTarget(listOf(alert), firing = listOf(alert, alert(*down, "zone" to "a")))

        val draft = checkNotNull(drafts.acknowledge(target, creator = "D", rules = SilenceRules()))

        assertEquals(listOf(alert), target.firing.filter(draft::matches))
        val saved =
            silence(state = SilenceState.ACTIVE, start = NOW, end = draft.end, comment = draft.comment)
                .copy(matchers = draft.matchers)
        assertTrue(saved.isAcknowledgement)
    }

    /** The shared labels are all that a silence of a group says, so it is also for a later alert that has them. */
    @Test
    fun `a silence for several alerts leaves out nothing`() {
        val group = listOf(alert, alert(*down, "zone" to "a"))
        val target = SilenceTarget(group, firing = group + alert(*down, "pod" to "b"))

        val draft =
            checkNotNull(
                drafts.silence(target = target, end = NOW.plusSeconds(60), creator = "D", comment = "W"),
            )

        assertEquals(alert.labels, draft.matchers.associate { it.name to it.value })
    }

    /** The number of the matched alerts is then higher than the one of the chosen alerts. */
    @Test
    fun `an alert with the same labels stays in, because no matcher can leave it out`() {
        val twin = alert.copy(fingerprint = Fingerprint("twin"))

        assertTrue(draftFor(twin).matches(twin))
    }

    private fun draftFor(
        vararg others: Alert,
        selected: List<Alert> = listOf(alert),
    ): SilenceDraft {
        val target = SilenceTarget(listOf(alert), firing = others.toList() + alert, selected = selected)
        val draft = drafts.silence(target = target, end = NOW.plusSeconds(60), creator = "D", comment = "W")
        return checkNotNull(draft)
    }

    private fun SilenceDraft.excluded() = matchers.filter { it.value.isEmpty() }.map { it.name }
}
