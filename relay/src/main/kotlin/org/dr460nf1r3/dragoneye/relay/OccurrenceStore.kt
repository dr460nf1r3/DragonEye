package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.dr460nf1r3.dragoneye.core.alerts.limitedTo
import java.nio.file.Path
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant

/**
 * The history in one SQLite file. An occurrence is an alert and the time of its start, so a repeated notification
 * changes the entry and adds none. A connection must have only one thread, so each dispatcher has one. The queries
 * have their own one, so a slow query does not delay a notification.
 */
class OccurrenceStore(
    file: Path,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) : AutoCloseable {
    private val connection: Connection = openDatabase(file)
    private val reader: Connection = openDatabase(file)

    suspend fun save(
        alerts: List<WebhookMessage.Alert>,
        now: Instant,
    ) {
        transaction { write(SAVE, alerts, now) }
    }

    /**
     * Makes the open entries equal to the alerts that were [firing] when the relay [askedAt] Alertmanager. An entry
     * with a newer notification does not change.
     */
    suspend fun sync(
        firing: List<WebhookMessage.Alert>,
        askedAt: Instant,
    ) {
        transaction {
            write(SAVE_OLDER, firing, askedAt)
            connection.prepareStatement(END_OTHERS).use { statement ->
                statement.setAll(askedAt.toEpochMilli())
                statement.executeUpdate()
            }
        }
    }

    /**
     * Only finds what is also in the [scope]. The entry before the page must be in it too, because the page would
     * otherwise tell when a foreign alert started. Stops at the next row after a cancellation.
     */
    suspend fun find(
        query: HistoryQuery,
        scope: AlertScope,
    ): HistoryPage =
        withContext(readDispatcher) {
            if (query.before?.let { isIn(scope, it) } != false) {
                pageOf(query, scope) { ensureActive() }
            } else {
                HistoryPage(emptyList(), next = null)
            }
        }

    private fun pageOf(
        query: HistoryQuery,
        scope: AlertScope,
        beforeRow: () -> Unit,
    ): HistoryPage {
        val limit = query.limit.coerceIn(1..HistoryQuery.MAX_LIMIT)
        val (start, end) = query.range
        val found =
            reader.prepareStatement(FIND).use { statement ->
                statement.setAll(end.toEpochMilli(), start.toEpochMilli(), query.fingerprint?.value, query.before)
                statement.executeQuery().use { rows ->
                    rows.takeMatching(scope.limitedTo(query.matchers), limit + 1, beforeRow)
                }
            }
        val page = found.take(limit)
        return HistoryPage(page, next = page.lastOrNull()?.id.takeIf { found.size > limit })
    }

    private fun isIn(
        scope: AlertScope,
        id: Long,
    ): Boolean =
        reader
            .read("SELECT labels FROM occurrence WHERE id = ?", id) { labels() }
            .any(scope::accepts)

    /** Deletes each occurrence that ended before the [limit], or of which nothing was heard since then. */
    suspend fun deleteBefore(limit: Instant): Unit =
        withContext(dispatcher) {
            connection.prepareStatement(DELETE).use { statement ->
                statement.setAll(limit.toEpochMilli())
                statement.executeUpdate()
            }
        }

    private suspend fun transaction(work: () -> Unit) {
        withContext(dispatcher) { connection.transaction(work) }
    }

    private fun write(
        command: String,
        alerts: List<WebhookMessage.Alert>,
        now: Instant,
    ) {
        connection.prepareStatement(command).use { statement ->
            alerts.forEach { alert ->
                val isResolved = alert.status == WebhookMessage.Status.RESOLVED
                statement.setAll(
                    alert.fingerprint,
                    alert.startsAt.toEpochMilli(),
                    alert.endsAt.toEpochMilli().takeIf { isResolved },
                    now.toEpochMilli(),
                    Json.encodeToString(alert.labels),
                    Json.encodeToString(alert.annotations),
                    alert.generatorUrl.ifBlank { null },
                )
                statement.executeUpdate()
            }
        }
    }

    override fun close() {
        reader.close()
        connection.close()
    }

    private companion object {
        const val SAVE =
            """
            INSERT INTO occurrence
                (fingerprint, started_at, resolved_at, notified_at, labels, annotations, generator_url)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (fingerprint, started_at) DO UPDATE SET
                resolved_at = excluded.resolved_at,
                notified_at = excluded.notified_at,
                annotations = excluded.annotations,
                generator_url = excluded.generator_url
            """

        const val SAVE_OLDER = "$SAVE WHERE notified_at < excluded.notified_at"

        /** [SAVE_OLDER] gave the time to each alert that fires, so the others have an older one. */
        const val END_OTHERS = "UPDATE occurrence SET resolved_at = ?1 WHERE resolved_at IS NULL AND notified_at < ?1"

        const val FIND =
            """
            SELECT * FROM occurrence
            WHERE started_at <= ?1
                AND (resolved_at IS NULL OR resolved_at >= ?2)
                AND (?3 IS NULL OR fingerprint = ?3)
                AND (?4 IS NULL OR (started_at, id) < (SELECT started_at, id FROM occurrence WHERE id = ?4))
            ORDER BY started_at DESC, id DESC
            """

        const val DELETE = "DELETE FROM occurrence WHERE coalesce(resolved_at, notified_at) < ?"

        /** Reads only as many rows as the page needs. SQLite has no regular expressions, so the matchers run here. */
        fun ResultSet.takeMatching(
            scope: AlertScope,
            count: Int,
            beforeRow: () -> Unit,
        ): List<AlertOccurrence> =
            generateSequence {
                beforeRow()
                if (next()) toOccurrence() else null
            }.filter { scope.accepts(it.labels) }
                .take(count)
                .toList()

        fun ResultSet.labels(): Map<String, String> = Json.decodeFromString(getString("labels"))

        fun ResultSet.toOccurrence(): AlertOccurrence =
            AlertOccurrence(
                id = getLong("id"),
                fingerprint = Fingerprint(getString("fingerprint")),
                labels = labels(),
                annotations = Json.decodeFromString(getString("annotations")),
                startedAt = Instant.ofEpochMilli(getLong("started_at")),
                resolvedAt = getLong("resolved_at").takeUnless { wasNull() }?.let(Instant::ofEpochMilli),
                notifiedAt = Instant.ofEpochMilli(getLong("notified_at")),
                generatorUrl = getString("generator_url"),
            )
    }
}
