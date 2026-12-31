package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private const val HOST = "https://grafana.example.org"

class SharedLinkTest {
    private val home = profile(name = "home", url = HOST)

    @Test
    fun `the time, the zone and the variables come from the address`() {
        val query = "orgId=1&from=now-3h&to=now&timezone=utc&var-job=node&var-job=a%20b&var-site="
        val link = dashboardIn("$HOST/d/nodes/linux-nodes?$query")

        assertEquals(listOf(home), link.profiles)
        assertEquals("nodes", link.dashboard.uid)
        assertEquals(null, link.panel)
        val start = link.dashboard.start
        assertEquals(TimeWindow(from = "now-3h", to = "now"), start.window)
        assertEquals(DashboardZone.Fixed("UTC"), start.timeZone)
        assertEquals(mapOf("job" to chosen("node", "a b"), "site" to chosen()), start.selection.values)
        assertEquals("an unknown zone", DashboardStart(), dashboardIn("$HOST/d/nodes?timezone=Mars").dashboard.start)
    }

    @Test
    fun `the address of one panel names it`() {
        val panels =
            mapOf(
                "d/nodes/title?viewPanel=2" to "2",
                "d/nodes?viewPanel=panel-12&from=now-1h&to=now" to "12",
                "d-solo/nodes/title?panelId=panel-3" to "3",
                "d-solo/nodes?panelId=4" to "4",
                "d/nodes?viewPanel=eu%24panel-12" to null,
                "d/nodes?viewPanel=" to null,
                "d/nodes?viewPanel=../x" to null,
            )

        panels.forEach { (page, panel) ->
            val link = dashboardIn("$HOST/$page")
            assertEquals(page, "nodes", link.dashboard.uid)
            assertEquals(page, panel?.let(::PanelKey), link.panel)
        }
    }

    @Test
    fun `the link is found between other words`() {
        val texts =
            listOf(
                "Look at this ($HOST/d/nodes).",
                "Linux nodes\n$HOST/d/nodes\nSent from my phone",
                "<$HOST/d/nodes>, and also https://other.example/d/x!",
                "https://other.example/d/x $HOST/goto/abc $HOST/alerting $HOST/d/nodes $HOST/d/disks",
                "HTTPS://Grafana.Example.org:443/d/nodes",
            )

        texts.forEach { assertEquals(it, "nodes", dashboardIn(it).dashboard.uid) }
    }

    @Test
    fun `a server is the same only with an equal scheme, host, port and path`() {
        val others =
            listOf(
                "http://grafana.example.org/d/nodes",
                "$HOST:8443/d/nodes",
                "$HOST.evil.example/d/nodes",
                "$HOST@evil.example/d/nodes",
                "$HOST:443@evil.example/d/nodes",
                "$HOST\\@evil.example/d/nodes",
                "$HOST%2F@evil.example/d/nodes",
                "$HOST./d/nodes",
                "https://gr\u0430fana.example.org/d/nodes",
                "https://grafana\u3002example.org/d/nodes",
                "https://evil.example/?u=$HOST/d/nodes",
                "https://evil.example/#$HOST/d/nodes",
            )
        assertEquals(others.map { SharedLink.OtherServer }, others.map { sharedLinkIn(it, listOf(home)) })

        val below = profile(name = "below", url = "$HOST/grafana")
        val near = listOf("$HOST/grafana2/d/nodes", "$HOST/d/nodes", "$HOST/other/grafana/d/nodes")
        assertEquals(near.map { SharedLink.OtherServer }, near.map { sharedLinkIn(it, listOf(below)) })
    }

    @Test
    fun `a user in the address changes nothing`() {
        val link = dashboardIn("https://admin@grafana.example.org/d/nodes")

        assertEquals(SharedLink.ToDashboard(listOf(home), OneDashboard("nodes", DashboardStart()), null), link)
    }

    @Test
    fun `no path leads out of the Grafana of a profile`() {
        val below = profile(name = "below", url = "$HOST/grafana")
        val pages = listOf("../d/nodes", "d/../../d/nodes", "d/%2e%2e/api", "d/..%2Fapi", "/d/nodes", "%2e%2e/d/nodes")

        val links = pages.map { sharedLinkIn("$HOST/grafana/$it", listOf(home, below)) }
        assertEquals(pages.map { SharedLink.OtherPage }, links)
    }

    @Test
    fun `the end of the sentence is no part of the address`() {
        val uids =
            mapOf(
                "\u201C$HOST/d/nodes\u201D" to "nodes",
                "\u201E$HOST/d/nodes\u201C, sagt er" to "nodes",
                "$HOST/d/nodes\u00A0now" to "nodes",
                "'$HOST/d/nodes'?" to "nodes",
                "$HOST/d/aB3_" to "aB3_",
            )
        uids.forEach { (text, uid) -> assertEquals(text, uid, dashboardIn(text).dashboard.uid) }

        listOf(".*", "(a%7Cb)").forEach { value ->
            val start = dashboardIn("See $HOST/d/nodes?var-job=$value").dashboard.start
            assertEquals(mapOf("job" to chosen(value.replace("%7C", newValue = "|"))), start.selection.values)
        }
    }

    @Test
    fun `two hosts that Java cannot read are not the same`() {
        val odd = profile(name = "odd", url = "https://my_grafana")

        assertEquals(SharedLink.OtherServer, sharedLinkIn("https://evil_grafana/d/nodes", listOf(odd)))
    }

    @Test
    fun `the Grafana with the longest path has the page`() {
        val below = profile(name = "below", url = "$HOST/grafana/")
        val odd = profile(name = "odd", url = "$HOST/d")
        val all = listOf(home, below, odd)

        assertEquals(listOf(below), dashboardIn("$HOST/grafana/d/nodes", all).profiles)
        assertEquals(listOf(home), dashboardIn("$HOST/d/nodes", listOf(home, below)).profiles)
        assertEquals(listOf(odd), dashboardIn("$HOST/d/d/nodes", all).profiles)
        assertEquals(SharedLink.Short, sharedLinkIn("$HOST/grafana/goto/abc?orgId=1", all))
    }

    @Test
    fun `all profiles with the server are possible`() {
        val second = profile(name = "second", url = "https://GRAFANA.example.org/")

        assertEquals(listOf(home, second), dashboardIn("$HOST/d/nodes", listOf(home, second)).profiles)
    }

    @Test
    fun `any other text says why nothing opens`() {
        val reasons =
            mapOf(
                "" to SharedLink.Missing,
                "The disk is full" to SharedLink.Missing,
                "grafana.example.org/d/nodes" to SharedLink.Missing,
                "intent://grafana.example.org/d/nodes" to SharedLink.Missing,
                "javascript:alert(1)" to SharedLink.Missing,
                "file:///d/nodes" to SharedLink.Missing,
                "content://grafana.example.org/d/nodes" to SharedLink.Missing,
                "https://" to SharedLink.Missing,
                "https://[/d/nodes" to SharedLink.Missing,
                "$HOST/goto/abc" to SharedLink.Short,
                HOST to SharedLink.OtherPage,
                "$HOST/alerting/list" to SharedLink.OtherPage,
                "$HOST/d/" to SharedLink.OtherPage,
                "$HOST/d/%2e%2e/x" to SharedLink.OtherPage,
                "$HOST/d/a%2Fb" to SharedLink.OtherPage,
                "https://other.example/d/nodes" to SharedLink.OtherServer,
            )

        reasons.forEach { (text, reason) -> assertEquals(text, reason, sharedLinkIn(text, listOf(home))) }
        assertEquals(SharedLink.OtherServer, sharedLinkIn("$HOST/d/nodes", emptyList()))
    }

    @Test
    fun `a long or odd text ends in a normal answer`() {
        val odd =
            listOf(
                "https://".repeat(100_000),
                "$HOST/d/${"%zz\u0000\uD800".repeat(5_000)}",
                "$HOST/d/nodes?${"&=%&var-=".repeat(5_000)}",
                "$HOST/d/nodes?from=%00&to=%F0%9F&viewPanel=${"9".repeat(5_000)}",
                (1..10_000).joinToString(" ") { "https://a$it.example" },
            )

        odd.forEach { sharedLinkIn(it, listOf(home)) }
        assertEquals("behind the limit", SharedLink.Missing, sharedLinkIn(" ".repeat(20_000) + HOST, listOf(home)))
    }

    private fun profile(
        name: String,
        url: String,
    ): Profile = SAMPLE_PROFILE.copy(id = ProfileId(name), name = name, grafanaUrl = url)

    private fun chosen(vararg values: String) =
        VariableValue.Chosen(values.map { VariableOption(text = it, value = it) })

    private fun dashboardIn(
        text: String,
        profiles: List<Profile> = listOf(home),
    ) = sharedLinkIn(text, profiles) as SharedLink.ToDashboard
}
