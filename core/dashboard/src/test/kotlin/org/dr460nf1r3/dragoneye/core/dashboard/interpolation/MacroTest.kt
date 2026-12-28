package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** Ported from the tests in `packages/scenes/src/variables/macros` of Grafana Scenes 9.3.0 (Apache-2.0). */
class MacroTest {
    private val fixed = TimeWindow(from = "2023-05-23T06:09:57.073Z", to = "2023-05-23T07:09:57.073Z")
    private val user =
        Account(
            userId = "10",
            login = "user_login",
            email = "user_email",
            organizationId = "15",
            organization = "My org",
        )

    @Test
    fun `gives the parts of the address`() {
        val query = "from=now-5m&to=now&timezone=browser&var-test=hello&var-test2=world"
        val expected =
            mapOf(
                "\$__url" to "/grafana/d/node?$query",
                "\${__url.path}" to "/grafana/d/node",
                "\${__url.params}" to "?$query",
                "\${__url.params:exclude:from,var-test}" to "?to=now&timezone=browser&var-test2=world",
                "\${__url.params:include:from,var-test}" to "?from=now-5m&var-test=hello",
                "\$__url_time_range" to "from=now-5m&to=now&timezone=browser",
                "\$__all_variables" to "var-test=hello&var-test2=world",
                "\${__all_variables:percentencode}" to "var-test=hello&var-test2=world",
            )

        assertReplaced(
            expected,
            using(
                variable(
                    name = "test",
                    value = "hello",
                ),
                variable(
                    name = "test2",
                    value = "world",
                ),
            ),
        )
        assertEquals("%2Fgrafana%2Fd%2Fnode%3F", using().plain("\${__url:percentencode}").substringBefore("from"))
    }

    @Test
    fun `the address of a server without a path starts with the dashboard`() {
        assertEquals("/d/node", using(grafanaUrl = "https://stack.example").plain("\${__url.path}"))
    }

    @Test
    fun `the address has the value for All and no value that its dashboard keeps back`() {
        val options = optionsOf("a", "b")
        val all =
            ResolvedVariable(
                customVariable("cluster", options, MULTI_WITH_ALL.copy(allValue = ".*")),
                options,
                VariableValue.All,
            )
        val skipped = customVariable("server", options).copy(traits = VariableTraits(isInLinks = false))
        val constant =
            Variable.Constant(
                name = "constant",
                label = null,
                isHidden = true,
                saved = chosen("Muahaha"),
            )

        val interpolation = using(all, ResolvedVariable(skipped, options, chosen("a")), resolved(constant, "Muahaha"))

        assertEquals("var-cluster=%24__all", interpolation.plain("\$__all_variables"))
    }

    @Test
    fun `gives the user and the organization`() {
        val expected =
            mapOf(
                "\$__user" to "10",
                "\${__user.id}" to "10",
                "\${__user.login}" to "user_login",
                "\${__user.email}" to "user_email",
                "\$__org" to "15",
                "\${__org.id}" to "15",
                "\${__org.name}" to "My org",
                "\${__org.name:percentencode}" to "My%20org",
                "apis/namespaces/\${__namespace}/x" to "apis/namespaces/org-15/x",
            )

        assertReplaced(expected, using(account = user.copy(namespace = "org-15")))
    }

    @Test
    fun `leaves the names of an unknown user`() {
        val text = "\$__user \${__org.name} \$__namespace"

        assertEquals(text, using().plain(text))
    }

    @Test
    fun `gives the time range and the time zone`() {
        val interpolation = using(window = fixed, zone = DashboardZone.Fixed("Africa/Abidjan"))

        assertEquals("1684822197073 1684825797073", interpolation.plain("\$__from \$__to"))
        assertEquals("2023", interpolation.plain("\${__to:date:YYYY}"))
        assertEquals("2023-05-23 06:09:57", interpolation.label("\$__from"))
        assertEquals("Africa/Abidjan", interpolation.plain("\$__timezone"))
        assertEquals("Africa%2FAbidjan", interpolation.plain("\$__url_time_range").substringAfter("timezone="))
    }

    /** Only the server or the plugin knows the interval of a query. */
    @Test
    fun `leaves the interval`() {
        val text = "\${__interval} \$__interval \${__interval_ms} \$__theme \${__theme.colors.text.primary}"

        assertEquals(text, using().plain(text))
    }

    private fun assertReplaced(
        expected: Map<String, String>,
        interpolation: Interpolation,
    ) = assertEquals(expected, expected.mapValues { (text, _) -> interpolation.plain(text) })

    private fun using(
        vararg variables: ResolvedVariable,
        window: TimeWindow = TimeWindow(from = "now-5m", to = "now"),
        zone: DashboardZone = DashboardZone.Device,
        account: Account? = null,
        grafanaUrl: String = "https://stack.example/grafana/",
    ): Interpolation {
        val profile = SAMPLE_PROFILE.copy(grafanaUrl = grafanaUrl)
        val resolved =
            ResolvedDashboard(
                dashboard = dashboard().copy(timeZone = zone),
                variables = variables.toList(),
                rows = emptyList(),
                account = account,
            )
        val period = QueryPeriod(Instant.parse("2026-12-27T12:00:00Z"), ZoneId.of("Africa/Abidjan"))
        return Interpolation(
            variables.toList(),
            checkNotNull(
                globalsOf(
                    profile = profile,
                    resolved = resolved,
                    window = window,
                    period = period,
                ),
            ),
        )
    }

    private fun variable(
        name: String,
        value: String,
    ) = resolved(customVariable(name, optionsOf(value)), value)

    private fun resolved(
        variable: Variable,
        value: String,
    ) = ResolvedVariable(variable, optionsOf(value), chosen(value))
}
