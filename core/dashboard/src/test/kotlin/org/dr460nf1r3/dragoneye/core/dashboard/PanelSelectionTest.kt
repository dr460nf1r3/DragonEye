package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Conditions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.asLinked
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionFrom
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private val INNER = SectionKey("inner")

class PanelSelectionTest {
    @Test
    fun `asks with the values of the user`() =
        runTest {
            val bench = EngineBench(this)
            bench.catalog.dashboards +=
                dashboard(rowOf(panel("a", expression = $$"""up{job="$job"}""")), variables = listOf(text("job")))
            bench.panels.answer = { Outcome.Success(result(3.0)) }

            bench.reader
                .read(
                    profile = SAMPLE_PROFILE,
                    uid = "node",
                    panel = PanelKey("a"),
                    selection = selecting("job" to chosen("mysql")),
                )

            assertEquals(
                listOf("up{job=\"mysql\"}"),
                bench.panels.requests
                    .flatMap { it.targets }
                    .map { it.expression },
            )
        }

    @Test
    fun `finds the variables behind a panel, also the ones of another variable and of a condition`() =
        runTest {
            val variables =
                listOf(text("zone"), queryVariable("host", query = $$"""label_values(up{zone="$zone"}, host)""")) +
                    listOf(text("debug"), text("other"), text("parent"))
            val inner =
                rowOf(
                    panel("a", expression = $$"""up{host="$host", disk="$disk"}""").copy(conditions = whenSet("debug")),
                ).copy(
                    key = INNER,
                    parent = SectionKey("outer"),
                    variables = listOf(text("disk")),
                )
            val outer = rowOf().copy(key = SectionKey("outer"), conditions = whenSet("parent"))
            val bench = EngineBench(this)
            bench.catalog.dashboards += dashboard(outer, inner, variables = variables)

            val names = setOf("zone", "host", "debug", "parent")
            assertEquals(
                names.mapTo(mutableSetOf()) { VariableKey(it) } + VariableKey("disk", INNER),
                bench.listed("a").variables,
            )
        }

    @Test
    fun `a variable in the title or in the names of the values counts too`() =
        runTest {
            val named = panel("a", expression = "up", title = $$"Load of $host")
            val fields = named.fields.copy(defaults = named.fields.defaults.copy(displayName = $$"$unit"))
            val bench = EngineBench(this)
            bench.catalog.dashboards +=
                dashboard(
                    rowOf(named.copy(fields = fields)),
                    variables = listOf(text("host"), text("unit"), text("job")),
                )

            assertEquals(setOf(VariableKey("host"), VariableKey("unit")), bench.listed("a").variables)
        }

    @Test
    fun `keeps only the values behind the panel`() =
        runTest {
            val bench = EngineBench(this)
            bench.catalog.dashboards +=
                dashboard(
                    rowOf(panel("a", expression = $$"""up{job="$job", disk="$disk"}"""))
                        .copy(key = INNER, variables = listOf(text("disk"))),
                    variables = listOf(text("job"), text("other")),
                )
            val section = mapOf("disk" to chosen("sda"), "gone" to chosen("x"))
            val all =
                selecting("job" to chosen("mysql"), "other" to chosen("secret"))
                    .copy(sections = mapOf(INNER to section))

            assertEquals(
                selecting("job" to chosen("mysql")).copy(sections = mapOf(INNER to mapOf("disk" to chosen("sda")))),
                bench.listed("a").selectionFrom(all),
            )
            assertEquals(
                setOf(VariableKey("job")),
                bench
                    .listed("a")
                    .selectionFrom(selecting("job" to chosen("x"), "other" to chosen("y")).asLinked())
                    .linked,
            )
        }

    @Test
    fun `a copy of a repeat exists with every selection`() =
        runTest {
            val host =
                customVariable(
                    name = "host",
                    options = chosen("web-1", "web-2").options,
                    choice = SEVERAL,
                    saved = VariableValue.All,
                )
            val bench = EngineBench(this)
            bench.catalog.dashboards +=
                dashboard(
                    rowOf(panel("a", expression = $$"""up{host="$host"}""").copy(repeat = "host")),
                    variables = listOf(host),
                )
            bench.panels.answer = { Outcome.Success(result(3.0)) }
            val key = "a/host=web-2"

            val selection = bench.listed(key).selectionFrom(selecting("host" to chosen("web-1")))

            assertEquals(selecting("host" to chosen("web-2")), selection)
            val reading =
                bench.reader.read(profile = SAMPLE_PROFILE, uid = "node", panel = PanelKey(key), selection = selection)
            assertEquals(PanelKey(key), checkNotNull((reading as Outcome.Success).value).panel.key)
        }

    private suspend fun EngineBench.listed(key: String): ListedPanel {
        val list = (reader.panels(SAMPLE_PROFILE, "node") as Outcome.Success).value
        return list.panels.single { it.panel.key.value == key }
    }
}

private val SEVERAL = Variable.Choice(isMulti = true, hasAll = true, allValue = null)

private fun text(name: String) = Variable.Textbox(name = name, label = null, isHidden = false, saved = chosen("1"))

private fun whenSet(name: String) =
    Conditions(
        items = listOf(Condition.OnVariable(name, Condition.OnVariable.Comparison.EQUALS, value = "1")),
        isEachNeeded = true,
        isShownWhenMet = true,
    )
