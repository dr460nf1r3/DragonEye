package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.matches
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.time.Instant

/**
 * The history in one SQLite file. An occurrence is an alert and the time of its start, so a repeated notification
 * changes the entry and adds none. One connection does all the work, so the [dispatcher] must have only one thread.
 */
class OccurrenceStore(
    file: Path,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) : AutoCloseable {
    private val connection: Connection =
        DriverManager.getConnection("jdbc:sqlite:$file").also { database ->
            database.createStatement().use { statement -> SCHEMA.forEach(statement::execute) }
        }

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

    suspend fun find(query: HistoryQuery): HistoryPage =
        withContext(dispatcher) {
            val limit = query.limit.coerceIn(1..HistoryQuery.MAX_LIMIT)
            connection.prepareStatement(FIND).use { statement ->
                val (start, end) = query.range
                statement.setAll(end.toEpochMilli(), start.toEpochMilli(), query.fingerprint?.value, query.before)
                val found = statement.executeQuery().use { rows -> rows.takeMatching(query, limit + 1) }
                val page = found.take(limit)
                HistoryPage(page, next = page.lastOrNull()?.id.takeIf { found.size > limit })
            }
        }

    /** Deletes each occurrence that ended before the [limit], or of which nothing was heard since then. */
    suspend fun deleteBefore(limit: Instant): Unit =
        withContext(dispatcher) {
            connection.prepareStatement(DELETE).use { statement ->
                statement.setAll(limit.toEpochMilli())
                statement.executeUpdate()
            }
        }

    private suspend fun transaction(work: () -> Unit) {
        withContext(dispatcher) {
            connection.autoCommit = false
            try {
                work()
                connection.commit()
            } finally {
                connection.rollback()
                connection.autoCommit = true
            }
        }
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
        connection.close()
    }

    private companion object {
        val SCHEMA =
            listOf(
                "PRAGMA journal_mode = WAL",
                """
                CREATE TABLE IF NOT EXISTS occurrence (
                    id INTEGER PRIMARY KEY,
                    fingerprint TEXT NOT NULL,
                    started_at INTEGER NOT NULL,
                    resolved_at INTEGER,
                    notified_at INTEGER NOT NULL,
                    labels TEXT NOT NULL,
                    annotations TEXT NOT NULL,
                    generator_url TEXT,
                    UNIQUE (fingerprint, started_at)
                ) STRICT
                """.trimIndent(),
                "CREATE INDEX IF NOT EXISTS occurrence_start ON occurrence (started_at, id)",
            )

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

        fun PreparedStatement.setAll(vararg values: Any?) {
            values.forEachIndexed { index, value -> setObject(index + 1, value) }
        }

        /** Reads only as many rows as the page needs. SQLite has no regular expressions, so the matchers run here. */
        fun ResultSet.takeMatching(
            query: HistoryQuery,
            count: Int,
        ): List<AlertOccurrence> =
            generateSequence { if (next()) toOccurrence() else null }
                .filter { occurrence -> query.matchers.all { it.matches(occurrence.labels) } }
                .take(count)
                .toList()

        fun ResultSet.toOccurrence(): AlertOccurrence =
            AlertOccurrence(
                id = getLong("id"),
                fingerprint = Fingerprint(getString("fingerprint")),
                labels = Json.decodeFromString(getString("labels")),
                annotations = Json.decodeFromString(getString("annotations")),
                startedAt = Instant.ofEpochMilli(getLong("started_at")),
                resolvedAt = getLong("resolved_at").takeUnless { wasNull() }?.let(Instant::ofEpochMilli),
                notifiedAt = Instant.ofEpochMilli(getLong("notified_at")),
                generatorUrl = getString("generator_url"),
            )
    }
}
