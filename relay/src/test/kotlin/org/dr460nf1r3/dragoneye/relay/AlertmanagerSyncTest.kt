package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.URI

class AlertmanagerSyncTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val logger = FakeLogger()

    @Test
    fun `takes the alerts that fire and ends the others`() =
        sync { server ->
            store.save(listOf(firing("Gone", minutesAgo = 9)), now = NOW.minusSeconds(60))
            server.enqueue(MockResponse(body = SILENCED))

            run()

            val (gone, silenced) = store.find(LAST_DAY).occurrences.sortedBy { it.labels["alertname"] }
            assertEquals(NOW, gone.resolvedAt)
            assertEquals(mapOf("alertname" to "Silenced"), silenced.labels)
            assertEquals("https://prometheus.example.org/graph", silenced.generatorUrl)
            assertNull(silenced.resolvedAt)
            assertEquals("/alertmanager/api/v2/alerts", server.takeRequest().url.encodedPath)
        }

    /** An answer that is not a list of alerts would end each alert of the history. */
    @Test
    fun `changes nothing without a valid answer`() =
        sync { server ->
            store.save(listOf(firing("Disk", minutesAgo = 9)), now = NOW.minusSeconds(60))
            val redirect = MockResponse(code = 302, headers = headersOf("Location", "/login"))
            val answers = listOf(MockResponse(code = 500, body = "[]"), MockResponse(body = "<p>Disk</p>"), redirect)
            answers.forEach(server::enqueue)

            repeat(answers.size) { run() }
            server.close()
            run()

            assertNull(
                store
                    .find(LAST_DAY)
                    .occurrences
                    .single()
                    .resolvedAt,
            )
            assertEquals("Only the first failure is news", 1, logger.lines.size)
            assertFalse("Disk" in "${logger.lines}")
        }

    @Test
    fun `an answer that stalls is a failure`() =
        sync(isStalled = true) { server ->
            server.enqueue(stalledAnswer())

            run()

            assertEquals(1, logger.lines.size)
        }

    @Test
    fun `reports each new failure`() =
        sync { server ->
            listOf(500, 200, 500).forEach { server.enqueue(MockResponse(code = it, body = "[]")) }

            repeat(times = 3) { run() }

            assertEquals(3, logger.lines.size)
        }

    private fun sync(
        isStalled: Boolean = false,
        test: suspend Scene.(MockWebServer) -> Unit,
    ) = runTest {
        MockWebServer().use { server ->
            server.start()
            OccurrenceStore(folder.root.toPath().resolve("relay.db")).use { store ->
                val address = URI("http://localhost:${server.port}/alertmanager/")
                val sync =
                    AlertmanagerSync(
                        address = address,
                        store = store,
                        clock = CLOCK,
                        logger = logger,
                        dispatcher = dispatcherFor(isStalled),
                    )
                Scene(store, sync).test(server)
            }
        }
    }

    private class Scene(
        val store: OccurrenceStore,
        private val sync: AlertmanagerSync,
    ) {
        suspend fun run() {
            sync.run()
        }
    }

    private companion object {
        const val SILENCED =
            """[{"annotations": {}, "endsAt": "2026-12-27T06:35:39.750Z", "fingerprint": "132905c2712edc7a",
            "receivers": [{"name": "default"}], "startsAt": "2026-12-27T05:25:39.748Z",
            "status": {"inhibitedBy": [], "mutedBy": [], "silencedBy": ["1"], "state": "suppressed"},
            "updatedAt": "2026-12-27T05:25:39.758Z", "generatorURL": "https://prometheus.example.org/graph",
            "labels": {"alertname": "Silenced"}}]"""
    }
}
