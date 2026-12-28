package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class OccurrenceStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val disk = firing("Disk", minutesAgo = 60)

    @Test
    fun `keeps an alert from the first notification to the resolution`() =
        history {
            save(listOf(disk), now = NOW.minusSeconds(60))
            val open = find(LAST_DAY).occurrences.single()
            save(listOf(disk.resolved(minutesAgo = 5)), now = NOW)

            val expected =
                AlertOccurrence(
                    id = open.id,
                    fingerprint = Fingerprint("print-Disk"),
                    labels = disk.labels,
                    annotations = disk.annotations,
                    startedAt = disk.startsAt,
                    resolvedAt = NOW - Duration.ofMinutes(5),
                    notifiedAt = NOW,
                    generatorUrl = disk.generatorUrl,
                )
            assertEquals(expected.copy(resolvedAt = null, notifiedAt = NOW.minusSeconds(60)), open)
            assertEquals(listOf(expected), find(LAST_DAY).occurrences)
        }

    /** Alertmanager continues an alert that comes back soon with the start that it had. */
    @Test
    fun `opens an occurrence again when the same one fires again`() =
        history {
            save(listOf(disk.resolved(minutesAgo = 5)), now = NOW)
            save(listOf(disk), now = NOW)

            val occurrence = find(LAST_DAY).occurrences.single()
            assertNull(occurrence.resolvedAt)
        }

    @Test
    fun `ends what Alertmanager does not have and opens it again`() =
        history {
            save(listOf(disk), now = NOW.minusSeconds(60))
            sync(emptyList(), askedAt = NOW.minusSeconds(30))
            assertEquals(NOW.minusSeconds(30), find(LAST_DAY).occurrences.single().resolvedAt)

            sync(listOf(disk), askedAt = NOW)
            assertNull(find(LAST_DAY).occurrences.single().resolvedAt)
        }

    /** The notification can be newer than the list, and the list then must not change the entry. */
    @Test
    fun `a notification that came during the request wins`() =
        history {
            save(listOf(disk.resolved(minutesAgo = 5), firing("New", minutesAgo = 0)), now = NOW)

            sync(listOf(disk), askedAt = NOW.minusMillis(1))

            val ends = find(LAST_DAY).occurrences.associate { it.labels["alertname"] to it.resolvedAt }
            assertEquals(mapOf("Disk" to NOW - Duration.ofMinutes(5), "New" to null), ends)
        }

    @Test
    fun `finds an occurrence that fired at some time in the range`() =
        history {
            save(listOf(firing("Before", minutesAgo = 60).resolved(minutesAgo = 50)), now = NOW)
            save(listOf(firing("Into", minutesAgo = 60).resolved(minutesAgo = 35)), now = NOW)
            save(listOf(firing("Open", minutesAgo = 60)), now = NOW)
            save(listOf(firing("Inside", minutesAgo = 30)), now = NOW)
            save(listOf(firing("After", minutesAgo = 10)), now = NOW)

            val range = TimeRange(start = NOW - Duration.ofMinutes(40), end = NOW - Duration.ofMinutes(20))

            assertEquals(listOf("Inside", "Open", "Into"), names(HistoryQuery(range)))
        }

    @Test
    fun `filters by the labels and by the alert`() =
        history {
            save(listOf(disk, firing("Load", minutesAgo = 1), firing("Disk", minutesAgo = 10)), now = NOW)

            val pattern = LabelMatcher(name = "alertname", value = "L.*", LabelMatcher.Operation.MATCHES)
            assertEquals(listOf("Load"), names(LAST_DAY.copy(matchers = listOf(pattern))))
            assertEquals(listOf("Disk", "Disk"), names(LAST_DAY.copy(fingerprint = Fingerprint("print-Disk"))))
        }

    /** A page must not skip or repeat an alert, also when two start in the same moment. */
    @Test
    fun `gives the history in pages`() =
        history {
            val alerts = listOf(5L, 3, 3, 3, 1).mapIndexed { index, minutes -> firing("A$index", minutes) }
            save(alerts, now = NOW)

            val pages = mutableListOf(find(LAST_DAY.copy(limit = 2)))
            while (pages.last().next != null) {
                pages += find(LAST_DAY.copy(limit = 2, before = pages.last().next))
            }

            assertEquals(listOf(2, 2, 1), pages.map { it.occurrences.size })
            val found = pages.flatMap { it.occurrences }.map { it.labels["alertname"] }
            assertEquals(listOf("A4", "A3", "A2", "A1", "A0"), found)
        }

    @Test
    fun `a page is never larger than the limit of the relay`() =
        history {
            save(List(HistoryQuery.MAX_LIMIT + 1) { firing("A$it", minutesAgo = 1) }, now = NOW)

            val sizes = listOf(Int.MAX_VALUE, 0, -1).map { find(LAST_DAY.copy(limit = it)).occurrences.size }

            assertEquals(listOf(HistoryQuery.MAX_LIMIT, 1, 1), sizes)
        }

    /** Somebody with the access token must not be able to stop the webhook. */
    @Test
    fun `a slow query does not delay a notification and ends when nobody waits`() =
        runBlocking {
            OccurrenceStore(file()).use { store ->
                store.saveSlowRows()
                val search = async { store.find(SLOW) }
                delay(300.milliseconds)

                withTimeout(2.seconds) { store.save(listOf(disk), now = NOW) }
                assertTrue("The query must still run", search.isActive)
                withTimeout(2.seconds) { search.cancelAndJoin() }
                val page = withTimeout(2.seconds) { store.find(LAST_DAY.copy(limit = 1)) }
                assertEquals(1, page.occurrences.size)
            }
        }

    @Test
    fun `deletes only what is over or forgotten`() =
        history {
            save(listOf(firing("Forgotten", minutesAgo = 60)), now = NOW - Duration.ofMinutes(50))
            save(listOf(firing("Long", minutesAgo = 60)), now = NOW)
            save(listOf(firing("Old", minutesAgo = 60).resolved(minutesAgo = 50)), now = NOW)
            save(listOf(firing("Recent", minutesAgo = 60).resolved(minutesAgo = 5)), now = NOW)

            deleteBefore(NOW - Duration.ofMinutes(30))

            assertEquals(setOf("Long", "Recent"), names(LAST_DAY).toSet())
        }

    @Test
    fun `keeps the history after a restart`() {
        history { save(listOf(disk), now = NOW) }

        history { assertEquals(listOf("Disk"), names(LAST_DAY)) }
    }

    private fun history(test: suspend OccurrenceStore.() -> Unit) =
        runTest { OccurrenceStore(file()).use { it.test() } }

    private fun file() = folder.root.toPath().resolve("relay.db")

    private suspend fun OccurrenceStore.names(query: HistoryQuery) =
        find(query).occurrences.map { it.labels["alertname"] }
}
