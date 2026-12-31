package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.decode
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.encode
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import java.net.URI
import java.net.URISyntaxException

internal const val DASHBOARD_PATH = "/d/"

internal val DEFAULT_PORTS: Map<String, Int> = mapOf("https" to 443, "http" to 80)

// A browser also encodes these signs, for example the space in the value of a variable, and keeps all others.
private val REFUSED_IN_ADDRESS = Regex("""[^!-~]|["<>\\^`\{|\}]""")

/** A page of one Grafana. The [path] is the one below the address of the server. */
internal class GrafanaPage(
    val path: String,
    val query: String,
) {
    /** The dashboard whose UID follows after the [start] of the path, or null. */
    fun dashboardAfter(start: String): OneDashboard? {
        val uid = if (path.startsWith(start)) decode(path.removePrefix(start).substringBefore('/')) else ""
        return if (uid.isUid) OneDashboard(uid, startOf(query)) else null
    }
}

/** The page of the Grafana at this address that has the [address], or null for a page of another server. */
internal fun URI.pageAt(address: URI): GrafanaPage? {
    val base = rawPath.orEmpty()
    val path = address.rawPath.orEmpty()
    val isInside = address.isOfWeb && origin == address.origin && (path == base || path.startsWith("$base/"))
    if (!isInside) return null
    return GrafanaPage(path = path.removePrefix(base), query = address.rawQuery.orEmpty())
}

internal fun parse(address: String): URI? =
    try {
        URI(REFUSED_IN_ADDRESS.replace(address) { encode(it.value) }).takeIf { it.isAbsolute }
    } catch (_: URISyntaxException) {
        null
    }

/** Other schemes than the ones of the web can start any app on the device. */
internal val URI.isOfWeb: Boolean
    get() = scheme.lowercase() in DEFAULT_PORTS && host != null

// A UID such as `..` leads to another path when the app asks the server for the dashboard.
private val String.isUid: Boolean get() = any { it != '.' } && '/' !in this

// Two addresses with an equal origin lead to the same server.
private val URI.origin: List<Any?>
    get() {
        val name = scheme?.lowercase()
        return listOf(name, host?.lowercase(), port.takeIf { it >= 0 } ?: DEFAULT_PORTS[name])
    }
