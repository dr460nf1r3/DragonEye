package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant

private val NOW = Instant.parse("2026-03-10T12:00:00Z")
private const val OLD_HINT = "The app does not know if this is still true."

@RunWith(RobolectricTestRunner::class)
class EmptinessTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an old answer has its time and is never good news`() {
        val recent = DataTime(NOW - Duration.ofMinutes(5))
        val texts = textsAt(recent, recent.copy(isOutdated = true), DataTime(NOW - Duration.ofHours(2)))

        texts.forEach { (list, texts) ->
            val (current, failed, old) = texts
            assertNotEquals("$list", OLD_HINT, current.explanation)
            assertTrue("${failed.title} has no time", "11:55" in failed.title)
            assertTrue("${old.title} has no time", "10:00" in old.title)
            listOf(failed, old).forEach { assertEquals(OLD_HINT to Severity.NEUTRAL, it.explanation to it.severity) }
        }
        assertEquals(
            Emptiness.entries.size,
            texts.values
                .map { it.last().title }
                .toSet()
                .size,
        )
        assertEquals(Severity.OK, texts.getValue(Emptiness.ALERTS).first().severity)
    }

    private fun textsAt(vararg times: DataTime): Map<Emptiness, List<EmptyText>> {
        var texts = emptyMap<Emptiness, List<EmptyText>>()
        compose.setContent {
            AtTime(NOW) { texts = Emptiness.entries.associateWith { list -> times.map { list.text(it) } } }
        }
        compose.waitForIdle()
        return texts
    }
}
