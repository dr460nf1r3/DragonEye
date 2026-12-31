package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SilenceExclusionTest {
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

        val extended = SilenceDrafts(CLOCK).extend(saved, by = SilencePeriod.ONE_HOUR.duration)

        assertEquals(draft.matchers, extended.matchers)
    }

    private fun draftFor(
        vararg others: Alert,
        selected: List<Alert> = listOf(alert),
    ): SilenceDraft {
        val draft =
            SilenceDrafts(CLOCK)
                .silence(alerts = listOf(alert), end = NOW.plusSeconds(60), creator = "D", comment = "W")
        return checkNotNull(draft).onlyFor(alert = alert, selected = selected, firing = others.toList() + alert)
    }

    private fun SilenceDraft.excluded() = matchers.filter { it.value.isEmpty() }.map { it.name }
}
