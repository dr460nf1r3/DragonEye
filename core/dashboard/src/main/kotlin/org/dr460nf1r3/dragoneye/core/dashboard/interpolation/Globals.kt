package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.time.momentText
import org.dr460nf1r3.dragoneye.core.dashboard.variables.SEARCH_FILTER
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.roundToLong

private const val MILLISECONDS_OF_A_SECOND = 1_000.0
private const val TIME_AS_TEXT = "YYYY-MM-DD HH:mm:ss"

// Grafana gives the ID for a part that it does not know.
private val WITH_DEFAULT = setOf("__user", "__org")

/** The names that have a value without a variable. A name can have a path, for example `__dashboard.uid`. */
internal class Globals(
    private val values: Map<String, String>,
    val zone: ZoneId = ZoneOffset.UTC,
    /** The names whose text for the user is not their value. */
    private val texts: Map<String, String> = emptyMap(),
    val address: PageAddress? = null,
    /** Decides the length of an automatic interval. */
    val range: TimeRange? = null,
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

    fun with(more: Map<String, String>): Globals = copied(values = values + more)

    fun withPage(address: PageAddress): Globals = copied(address = address)

    private fun copied(
        values: Map<String, String> = this.values,
        address: PageAddress? = this.address,
    ) = Globals(values = values, zone = zone, texts = texts, address = address, range = range)

    /** The names of the login. Without an [account], they stay in the text. */
    fun withAccount(account: Account?): Globals =
        if (account == null) {
            this
        } else {
            with(
                mapOf(
                    "__user" to account.userId,
                    "__user.login" to account.login,
                    "__user.email" to account.email,
                    "__org" to account.organizationId,
                    "__org.name" to account.organization,
                ) + listOfNotNull(account.namespace?.let { "__namespace" to it }),
            )
        }

    fun valueOf(name: String): String? = values[name]

    /** Null if there is no such name. */
    fun valueOf(reference: Reference): ReferencedValue? {
        val path = reference.path?.text
        val name = listOfNotNull(reference.name, path).joinToString(".")
        val value = values[name] ?: values[reference.name].takeIf { reference.name in WITH_DEFAULT }
        return value?.let { found ->
            ReferencedValue
                .single(reference.name, value = found, text = texts[name] ?: found)
                .copy(isFree = reference.name == SEARCH_FILTER && found.isNotEmpty())
        }
    }

    /** Null if the [reference] does not name a part of the address of the dashboard. The text can have [room] signs. */
    fun pageText(
        reference: Reference,
        variables: CurrentValues,
        room: Int,
    ): String? =
        if (reference.name in PageAddress.NAMES) {
            address?.textOf(reference, variables.addressQuery(room), room)
        } else {
            null
        }

    companion object {
        /** The names of Grafana that have a value in all texts of the [dashboard]. */
        fun forDashboard(
            dashboard: Dashboard,
            range: TimeRange,
            zone: ZoneId,
        ): Globals =
            Globals(
                values =
                    mapOf(
                        "__dashboard" to dashboard.title,
                        "__dashboard.title" to dashboard.title,
                        "__dashboard.uid" to dashboard.uid,
                        "__from" to "${range.start.toEpochMilli()}",
                        "__to" to "${range.end.toEpochMilli()}",
                        "__timezone" to zone.id,
                    ),
                zone = zone,
                range = range,
                texts = mapOf("__from" to textOf(range.start, zone), "__to" to textOf(range.end, zone)),
            )

        private fun textOf(
            instant: Instant,
            zone: ZoneId,
        ): String = instant.atZone(zone).momentText(TIME_AS_TEXT, Locale.ENGLISH)
    }
}
