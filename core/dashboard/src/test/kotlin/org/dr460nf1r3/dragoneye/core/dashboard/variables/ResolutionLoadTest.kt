package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

class ResolutionLoadTest {
    /** The largest dashboard of the specification. The limit is for a slow machine. */
    @Test(timeout = 20_000)
    fun `resolves 30 variables and 100 copies of a row`() =
        runTest {
            val values = List(100) { "host-$it" }.toTypedArray()
            val host =
                customVariable(
                    name = "v0",
                    options = optionsOf(*values),
                    choice = MULTI_WITH_ALL,
                    saved = VariableValue.All,
                )
            val others = List(29) { customVariable("v${it + 1}", optionsOf("\$v$it", "x"), MULTI_WITH_ALL) }
            val panels = List(10) { panel("$it", title = "\$v0 \$v29", expression = $$"""up{h="$v0",x="$v29"}""") }
            val row = rowOf(*panels.toTypedArray(), repeat = "v0")

            val resolved = EngineBench(this).resolve(dashboard(row, variables = listOf(host) + others))

            assertEquals(100, resolved.rows.size)
            assertEquals(1_000, resolved.rows.sumOf { it.panels.size })
        }

    @Test
    fun `asks for the login one time, and only for a dashboard that names it`() =
        runTest {
            val bench = EngineBench(this)
            bench.accounts.account =
                Outcome.Success(
                    Account(
                        userId = "7",
                        login = "dragon",
                        email = "",
                        organizationId = "1",
                        organization = "Main",
                    ),
                )
            val plain = dashboard(rowOf(panel("1", title = "Of \${__user.login}")))
            val named = plain.copy(hasAccountNames = true)

            bench.resolve(plain)
            assertEquals(0, bench.accounts.calls)
            val first = bench.resolve(named)
            bench.resolve(named, earlier = EarlierResolution(first, VariableSelection(), LAST_HOUR))

            assertEquals(1, bench.accounts.calls)
            assertEquals(
                "Of dragon",
                first.rows
                    .single()
                    .panels
                    .single()
                    .title,
            )
        }

    @Test
    fun `a dashboard opens without the login when the server does not tell it`() =
        runTest {
            val named = dashboard(rowOf(panel("1", title = "Of \${__user.login}"))).copy(hasAccountNames = true)

            val resolved = EngineBench(this).resolve(named)

            assertEquals(
                "Of \${__user.login}",
                resolved.rows
                    .single()
                    .panels
                    .single()
                    .title,
            )
        }
}
