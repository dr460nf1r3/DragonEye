package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** What a user with the group `db` can learn about the other alerts with a query that no app sends. */
class HistoryLimitsTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** The entries after a foreign one would tell when that alert started. */
    @Test
    fun `a page after the entry of a foreign alert is as empty as after no entry`() =
        history { anna ->
            val entries = page(ACCESS_TOKEN, LAST_DAY).occurrences.associateBy { it.labels["alertname"] }
            val ids = listOf("New", "Web").map { entries.getValue(it).id } + UNKNOWN

            val pages = ids.map { id -> page(anna, LAST_DAY.copy(before = id)) }

            assertEquals(
                listOf(listOf("Old"), emptyList(), emptyList()),
                pages.map { it.names() },
            )
        }

    @Test
    fun `the largest regular expressions of a query do not widen the history`() =
        history { anna ->
            val widest = List(4) { index -> pattern(".*|x{1000}|$index", Operation.MATCHES) }
            val foreign = List(4) { index -> pattern("db|x{1000}|$index", Operation.NOT_MATCHES) }

            assertEquals(listOf("New", "Old"), page(anna, LAST_DAY.copy(matchers = widest)).names())
            assertEquals(emptyList<String>(), page(anna, LAST_DAY.copy(matchers = foreign)).names())
            assertEquals(HttpStatusCode.BadRequest, ask(anna, LAST_DAY.copy(matchers = widest + widest)).status)
        }

    /** The body can have 64 KiB. Already the check of such an expression would need much memory. */
    @Test
    fun `refuses one long regular expression`() =
        history { anna ->
            val long = pattern("x{1000}".repeat(9_000), Operation.MATCHES)

            val answer = ask(anna, LAST_DAY.copy(matchers = listOf(long)))

            assertEquals(HttpStatusCode.BadRequest, answer.status)
            assertTrue(answer.bodyAsText(), "too large" in answer.bodyAsText())
        }

    private fun HistoryPage.names() = occurrences.map { it.labels["alertname"] }

    private fun pattern(
        value: String,
        operation: Operation,
    ) = LabelMatcher(name = "team", value = value, operation = operation)

    private fun history(test: suspend ApplicationTestBuilder.(String) -> Unit) =
        relayIn(folder.root.toPath()) { bench ->
            val alerts =
                listOf(
                    alertOf("New", team = "db", minutesAgo = 1),
                    alertOf("Web", team = "web", minutesAgo = 5),
                    alertOf("Old", team = "db", minutesAgo = 9),
                )
            bench.store.save(alerts, NOW)
            test(asOperator(folder.root.toPath()) { newUser("anna", UserLimits(groups = listOf("db"))) }.value)
        }

    private fun alertOf(
        name: String,
        team: String,
        minutesAgo: Long,
    ) = firing(name, minutesAgo).run { copy(labels = labels + ("team" to team)) }

    private suspend fun ApplicationTestBuilder.ask(
        token: String,
        query: HistoryQuery,
    ) = send(method = HttpMethod.Post, path = HistoryQuery.PATH, body = Json.encodeToString(query), token = token)

    private suspend fun ApplicationTestBuilder.page(
        token: String,
        query: HistoryQuery,
    ): HistoryPage {
        val answer = ask(token, query)
        assertEquals(HttpStatusCode.OK, answer.status)
        return Json.decodeFromString(answer.bodyAsText())
    }

    private companion object {
        const val UNKNOWN = 1_000L
    }
}
