package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.encode
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Address
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.junit.Assert.assertEquals
import org.junit.Test

private const val VALUE = "a&b=1#c?d+e=/f"
private const val PAGE = "https://wiki.example/?q="

/** Grafana also encodes each sign that can start another part of an address. */
class LinkValueTest {
    private val typed = Variable.Textbox(name = "typed", label = null, isHidden = false, saved = null)
    private val offered = customVariable("offered", optionsOf(VALUE))
    private val all =
        customVariable(
            name = "all",
            options = optionsOf("a"),
            choice = MULTI_WITH_ALL.copy(allValue = $$"$typed|x"),
            saved = VariableValue.All,
        )

    @Test
    fun `the value of a variable cannot add a part to the address of a link`() =
        runTest {
            val code = encode(VALUE)
            val expected =
                mapOf(
                    $$"$typed" to code,
                    $$"${typed:raw}" to code,
                    $$"${typed:uriencode}" to code,
                    $$"${typed:percentencode}" to code,
                    $$"${typed:queryparam}" to "var-typed=$code",
                    $$"$offered" to code,
                    $$"${offered:csv}" to code,
                    $$"${offered:raw}" to VALUE,
                    $$"$all" to code + "%7Cx",
                )
            val bench = EngineBench(this)
            val urls = expected.keys.map { PAGE + it }
            val links =
                urls.map { DashboardLink(title = "x", target = Address(it), hasTime = false, hasVariables = false) }
            val panel = panel("1").copy(links = urls.map { DataLink(title = "x", url = it) })
            val source = dashboard(rowOf(panel), variables = listOf(typed, offered, all)).copy(links = links)

            val resolved = bench.resolve(source, selecting("typed" to chosen(VALUE)))
            val inPanel =
                bench.viewer
                    .links(viewOf(resolved, "1"), PanelKey("1"))
                    ?.own
                    .orEmpty()

            listOf(resolved.links, inPanel).forEach { found ->
                assertEquals(expected, expected.keys.zip(found) { url, link -> url to found(link.target) }.toMap())
            }
        }

    private fun found(target: Any): String = (target as Browser).url.removePrefix(PAGE)
}
