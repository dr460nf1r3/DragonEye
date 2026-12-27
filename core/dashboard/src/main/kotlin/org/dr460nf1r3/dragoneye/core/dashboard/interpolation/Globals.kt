package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

private const val MILLISECONDS_OF_A_SECOND = 1_000.0
private const val DATE_FORMAT = "date"
private const val ISO_DATE = "iso"
private const val EPOCH_SECONDS = "seconds"
private val ISO_WITH_MILLISECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

/** The names that have a value without a variable. A name can have a path, for example `__dashboard.uid`. */
internal class Globals(
    private val values: Map<String, String>,
) {
    /**
     * A variable query goes to Prometheus itself, so the app must replace the macros that the data source replaces in
     * the query of a panel. The interval is the one of Grafana, because such a query has no graph and thus no width.
     */
    fun withMacros(range: TimeRange): Globals {
        val milliseconds = Duration.between(range.start, range.end).toMillis()
        val seconds = (milliseconds / MILLISECONDS_OF_A_SECOND).roundToLong()
        val macros =
            mapOf(
                "__range" to "${seconds}s",
                "__range_s" to "$seconds",
                "__range_ms" to "$milliseconds",
                "__interval" to "15s",
                "__interval_ms" to "15000",
            )
        return with(macros)
    }

    fun with(more: Map<String, String>): Globals = Globals(values + more)

    /** Null if there is no such name, or if the app does not know the date format. */
    fun textOf(reference: Reference): String? {
        val value = values[listOfNotNull(reference.name, reference.path).joinToString(".")]
        val format = reference.format.orEmpty()
        return if (format.substringBefore(':') == DATE_FORMAT) {
            value?.toLongOrNull()?.let { dateOf(Instant.ofEpochMilli(it), format.substringAfter(':', ISO_DATE)) }
        } else {
            value
        }
    }

    private fun dateOf(
        instant: Instant,
        format: String,
    ): String? =
        when (format) {
            ISO_DATE -> ISO_WITH_MILLISECONDS.format(instant)
            EPOCH_SECONDS -> instant.epochSecond.toString()
            else -> null
        }

    companion object {
        /** The names of Grafana that have a value in all texts of the [dashboard]. */
        fun forDashboard(
            dashboard: Dashboard,
            range: TimeRange,
        ): Globals =
            Globals(
                mapOf(
                    "__dashboard" to dashboard.title,
                    "__dashboard.title" to dashboard.title,
                    "__dashboard.uid" to dashboard.uid,
                    "__from" to "${range.start.toEpochMilli()}",
                    "__to" to "${range.end.toEpochMilli()}",
                ),
            )
    }
}
