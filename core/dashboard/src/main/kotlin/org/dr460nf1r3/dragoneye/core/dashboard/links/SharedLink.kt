package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.net.URI

private const val SHORT_PATH = "/goto/"
private const val PANEL_PATH = "/d-solo/"

// Another app decides about the text, so its length and its number of addresses have a limit.
private const val LONGEST_TEXT = 20_000
private const val MOST_ADDRESSES = 20
private val ADDRESS = Regex("""[hH][tT][tT][pP][sS]?://[^\p{Z}\p{Cc}<>"“”„«»]+""")
private const val SENTENCE_SIGNS = ".,;:!?'’…]}"

// Grafana 13 writes `panel-12`, and older versions write only the number. The values before the panel of a copy, as in
// `eu$panel-12`, have no names, so the copy is not known.
private val PANEL = Regex("""(?:panel-)?([0-9]+)""")

/** What a text of another app leads to. Only [ToDashboard] opens something. */
public sealed interface SharedLink {
    /** The text has no address of a web page. */
    public data object Missing : SharedLink

    /** No profile has the server of the address. */
    public data object OtherServer : SharedLink

    /** The server of a profile knows the page behind this link, and it only tells it with a redirect. */
    public data object Short : SharedLink

    /** A page of the server of a profile that is not a dashboard. */
    public data object OtherPage : SharedLink

    public data class ToDashboard(
        /** All profiles with the server of the address. There is at least one. */
        val profiles: List<Profile>,
        val dashboard: OneDashboard,
        /** The only panel that the link shows, or null for the dashboard. */
        val panel: PanelKey?,
    ) : SharedLink
}

/**
 * Finds the link in a [text] that can be from any app. The first address of a dashboard wins over all other addresses.
 * It only compares texts, so no server learns about it.
 */
public fun sharedLinkIn(
    text: String,
    profiles: List<Profile>,
): SharedLink =
    ADDRESS
        .findAll(text.take(LONGEST_TEXT))
        .take(MOST_ADDRESSES)
        .mapNotNull { parse(it.value.withoutEndOfSentence()) }
        .map { it.sharedLink(profiles) }
        .minByOrNull { it.rank }
        ?: SharedLink.Missing

// A bracket at the end belongs to the address if the address also opens one, as in the value `(a|b)`.
private fun String.withoutEndOfSentence(): String {
    val signs = if ('(' in this) SENTENCE_SIGNS else "$SENTENCE_SIGNS)"
    return trimEnd { it in signs }
}

private val SharedLink.rank: Int
    get() =
        when (this) {
            is SharedLink.ToDashboard -> 0
            SharedLink.Short -> 1
            SharedLink.OtherPage -> 2
            SharedLink.OtherServer -> 3
            SharedLink.Missing -> 4
        }

// A Grafana below a path can be on the server of another one. The longest path is then the right Grafana.
private fun URI.sharedLink(profiles: List<Profile>): SharedLink {
    val pages = profiles.mapNotNull { profile -> profile.pageAt(this)?.let { profile to it } }
    val page = pages.map { it.second }.minByOrNull { it.path.length }
    val dashboard = page?.run { dashboardAfter(DASHBOARD_PATH) ?: dashboardAfter(PANEL_PATH) }
    return when {
        page == null -> {
            SharedLink.OtherServer
        }

        page.path.startsWith(SHORT_PATH) -> {
            SharedLink.Short
        }

        dashboard == null -> {
            SharedLink.OtherPage
        }

        else -> {
            val owners = pages.filter { it.second.path == page.path }.map { it.first }
            SharedLink.ToDashboard(owners, dashboard, page.panel())
        }
    }
}

private fun Profile.pageAt(address: URI): GrafanaPage? = parse(grafanaUrl.trimEnd('/'))?.pageAt(address)

private fun GrafanaPage.panel(): PanelKey? {
    val parameters = parametersIn(query)
    val name = (parameters["viewPanel"] ?: parameters["panelId"])?.first().orEmpty()
    return PANEL.matchEntire(name)?.let { PanelKey(it.groupValues[1]) }
}
