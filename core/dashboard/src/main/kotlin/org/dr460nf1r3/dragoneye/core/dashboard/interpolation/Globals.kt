package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.time.automaticIntervals
import org.dr460nf1r3.dragoneye.core.dashboard.time.momentText
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

private const val MILLISECONDS_OF_A_SECOND = 1_000.0
private const val DATE_FORMAT = "date"
private const val ISO_DATE = "iso"
private const val EPOCH_SECONDS = "seconds"
private val ISO_WITH_MILLISECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

/** The names that have a value without a variable. A name can have a path, for example `__dashboard.uid`. */
internal class Globals(
    private val values: Map<String, String>,
    private val zone: ZoneId = ZoneOffset.UTC,
) {
    /**
     * A variable query goes to Prometheus itself, so the app must replace the macros that the data source replaces in
     * the query of a panel.
     */
    fun withRange(range: TimeRange): Globals {
        val milliseconds = Duration.between(range.start, range.end).toMillis()
        val seconds = (milliseconds / MILLISECONDS_OF_A_SECOND).roundToLong()
        val macros =
            mapOf(
                "__range" to "${seconds}s",
                "__range_s" to "$seconds",
                "__range_ms" to "$milliseconds",
            )
        return with(macros)
    }

    fun with(more: Map<String, String>): Globals = Globals(values + more, zone)

    fun valueOf(name: String): String? = values[name]

    /** Null if there is no such name. */
    fun textOf(reference: Reference): String? {
        val value = valueOf(listOfNotNull(reference.name, reference.path).joinToString("."))
        val format = reference.format.orEmpty()
        return if (format.substringBefore(':') == DATE_FORMAT) {
            value?.toLongOrNull()?.let { dateOf(Instant.ofEpochMilli(it), format.substringAfter(':', ISO_DATE)) }
        } else {
            value
        }
    }

    // A date in a query must not depend on the language of the phone.
    private fun dateOf(
        instant: Instant,
        format: String,
    ): String =
        when (format) {
            ISO_DATE -> ISO_WITH_MILLISECONDS.format(instant)
            EPOCH_SECONDS -> instant.epochSecond.toString()
            else -> instant.atZone(zone).momentText(format, Locale.ENGLISH)
        }

    companion object {
        /** The names of Grafana that have a value in all texts of the [dashboard]. */
        fun forDashboard(
            dashboard: Dashboard,
            range: TimeRange,
            zone: ZoneId,
        ): Globals =
            Globals(
                mapOf(
                    "__dashboard" to dashboard.title,
                    "__dashboard.title" to dashboard.title,
                    "__dashboard.uid" to dashboard.uid,
                    "__from" to "${range.start.toEpochMilli()}",
                    "__to" to "${range.end.toEpochMilli()}",
                ) + automaticIntervals(dashboard.variables, range),
                zone,
            )
    }
}
