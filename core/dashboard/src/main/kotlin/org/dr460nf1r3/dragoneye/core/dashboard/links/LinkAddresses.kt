package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.decode
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.encode
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.LinkBase
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.isWebAddress
import java.net.URI
import java.net.URISyntaxException

internal const val DASHBOARD_PATH = "/d/"
private const val VARIABLE_PREFIX = "var-"

// A browser also encodes these signs, for example the space in the value of a variable, and keeps all others.
private val REFUSED_IN_ADDRESS = Regex("""[^!-~]|["<>\\^`\{|\}]""")
private val DEFAULT_PORTS = mapOf("https" to 443, "http" to 80)

/** Tells the addresses of dashboards in the Grafana at [grafanaUrl] from all others. */
internal class LinkAddresses(
    grafanaUrl: String,
    uid: String,
) {
    /** The dashboard that has the links. */
    val base: LinkBase = LinkBase(grafanaUrl = grafanaUrl.trimEnd('/'), uid = uid)
    private val grafana = parse(base.grafanaUrl)

    /** Other schemes than the ones of the web can start any app on the device, so they are refused. */
    fun targetOf(url: String): ResolvedLink.Target {
        val address = parse(base.absolute(url))?.takeIf { it.scheme.lowercase() in DEFAULT_PORTS && it.host != null }
        return address?.let { dashboardAt(it) ?: pageAt(it.toString()) }
            ?: ResolvedLink.Target.Refused(url)
    }

    private fun pageAt(address: String) = ResolvedLink.Target.Browser(address).takeIf { isWebAddress(address) }

    private fun dashboardAt(address: URI): ResolvedLink.Target.OneDashboard? {
        val prefix = grafana?.rawPath.orEmpty() + DASHBOARD_PATH
        val isDashboard = grafana?.origin == address.origin && address.rawPath.startsWith(prefix)
        val uid = if (isDashboard) decode(address.rawPath.removePrefix(prefix).substringBefore('/')) else ""
        return if (uid.isEmpty()) null else ResolvedLink.Target.OneDashboard(uid, startOf(address.rawQuery.orEmpty()))
    }

    private fun startOf(query: String): DashboardStart {
        val parameters =
            query
                .split('&')
                .groupBy(
                    keySelector = { decode(it.substringBefore('=')) },
                    valueTransform = { decode(it.substringAfter('=', missingDelimiterValue = "")) },
                )
        val from = parameters["from"]?.first()
        val to = parameters["to"]?.first()
        val values =
            parameters
                .filterKeys { it.startsWith(VARIABLE_PREFIX) && it != VARIABLE_PREFIX }
                .entries
                .associate { (name, values) -> name.removePrefix(VARIABLE_PREFIX) to valueOf(values) }
        return DashboardStart(
            window = if (from.isNullOrEmpty() || to.isNullOrEmpty()) null else TimeWindow(from = from, to = to),
            selection = VariableSelection(values, fromLink = values.keys),
        )
    }

    // A selection without a value is `var-job=` in an address. Only the variable knows if a name means all options.
    private fun valueOf(values: List<String>): VariableValue =
        VariableValue.Chosen(
            values.filter { it.isNotEmpty() || values.size > 1 }.map { VariableOption(text = it, value = it) },
        )
}

/** The [url] with the address of Grafana before it, if it has only a path. */
internal fun LinkBase.absolute(url: String): String {
    val path = parse(grafanaUrl)?.rawPath.orEmpty()
    val isInside = url == path || url.startsWith("$path/")
    return when {
        url.startsWith("?") -> "$grafanaUrl$DASHBOARD_PATH$uid$url"
        url.startsWith("/") -> grafanaUrl + if (isInside) url.removePrefix(path) else url
        else -> url
    }
}

// Two addresses with an equal origin lead to the same server.
private val URI.origin: List<Any?>
    get() {
        val name = scheme?.lowercase()
        return listOf(name, host?.lowercase(), port.takeIf { it >= 0 } ?: DEFAULT_PORTS[name])
    }

private fun parse(address: String): URI? =
    try {
        URI(REFUSED_IN_ADDRESS.replace(address) { encode(it.value) }).takeIf { it.isAbsolute }
    } catch (_: URISyntaxException) {
        null
    }
