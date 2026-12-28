package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.asKept
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open
import org.dr460nf1r3.dragoneye.feature.dashboards.open.readChoices
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.queryVariable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

private val JOB = VariableKey("job")
private val HOST = VariableKey("host", SectionKey("Memory"))
private val NODE = VariableValue.Chosen(listOf(option("node")))
private val MYSQL = VariableValue.Chosen(listOf(option("mysql")))
private val LINK = DashboardStart(selection = VariableSelection(mapOf("job" to MYSQL)))
private val PROFILE = SAMPLE_PROFILE.id

class KeptChoiceTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard(row(panel("cpu")), row(panel("memory"), title = "Memory"))
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val selections = mutableListOf<VariableSelection>()

    init {
        screens.viewer.resolution = { dashboard, selection ->
            selections += selection
            Outcome.Success(resolved(dashboard))
        }
    }

    @Test
    fun `a dashboard opens with the values of the last time`() =
        runTest {
            screens.open().variables.run {
                choose(JOB, NODE)
                choose(HOST, VariableValue.All)
            }
            settle()
            screens.endProcess()
            screens.open()

            val expected =
                VariableSelection(
                    values = mapOf("job" to NODE),
                    sections = mapOf(SectionKey("Memory") to mapOf("host" to VariableValue.All)),
                )
            assertEquals(expected.asKept(), selections.last())
        }

    @Test
    fun `the value of a link wins and is only kept after a change of the user`() =
        runTest {
            keep(VariableSelection(mapOf("job" to NODE, "host" to VariableValue.All)))
            val viewModel = screens.open(start = LINK)
            val joined = VariableSelection(mapOf("job" to MYSQL, "host" to VariableValue.All))
            assertEquals(joined.copy(kept = setOf(VariableKey("host"))), selections.last())
            assertEquals(NODE, kept()?.run { values["job"] })

            viewModel.variables.choose(VariableKey("host"), NODE)
            settle()

            assertEquals(mapOf("job" to MYSQL, "host" to NODE), kept()?.values)
        }

    /** The dashboard tells what the text means, and a later choice of an option with the same text is another value. */
    @Test
    fun `the old name of All in a link counts one time`() =
        runTest {
            val all = VariableValue.Chosen(listOf(option("All")))
            val choice = Variable.Choice(isMulti = false, hasAll = true, allValue = null)
            val job = queryVariable("job", query = "label_values(job)").copy(choice = choice)
            screens.serve(source.copy(variables = listOf(job)))
            val link = VariableSelection(mapOf("job" to all), fromLink = setOf("job"))
            val viewModel = screens.open(start = DashboardStart(selection = link))
            assertEquals(VariableSelection(mapOf("job" to VariableValue.All)), selections.last())

            viewModel.variables.choose(VariableKey("job"), all)
            settle()

            assertEquals(VariableSelection(mapOf("job" to all)), selections.last())
        }

    @Test
    fun `a link to the open dashboard keeps the values that it does not name`() =
        runTest {
            val viewModel = screens.open()
            viewModel.variables.choose(HOST, NODE)
            settle()

            viewModel.follow(ResolvedLink("MySQL", OneDashboard(UID, LINK)))
            settle()

            assertEquals(MYSQL, selections.last().values["job"])
            assertEquals(mapOf("host" to NODE), selections.last().sections[SectionKey("Memory")])
        }

    @Test
    fun `reset goes back to the values of the dashboard, also the next time`() =
        runTest {
            keep(VariableSelection(mapOf("job" to NODE)))
            val viewModel = screens.open(start = LINK)

            viewModel.variables.reset()
            settle()

            assertEquals(VariableSelection(), selections.last())
            assertNull(kept())
        }

    @Test
    fun `the device never stores a value out of a log line`() =
        runTest {
            keep(VariableSelection(mapOf("job" to NODE)))
            screens.serve(source.copy(variables = listOf(lineVariable())))
            val saved = SavedStateHandle()
            val viewModel = screens.open(saved)
            assertEquals(VariableSelection(), selections.last())
            assertNull("The author added the variable later", kept())

            viewModel.variables.choose(VariableKey("attempt"), NODE)
            settle()

            assertEquals(mapOf("attempt" to NODE), selections.last().values)
            assertNull(kept())
            assertEquals(VariableSelection(), saved.readChoices().selection)
        }

    @Test
    fun `a new choice replaces the groups that an old link has under another name`() =
        runTest {
            val filters =
                Variable.Filters(
                    name = "filters",
                    label = null,
                    isHidden = false,
                    saved = null,
                    sourceUid = "prometheus",
                    oldGroupName = "groups",
                )
            val none = VariableValue.Filtered(emptyList())
            screens.serve(source.copy(variables = listOf(filters)))
            screens.viewer.resolution = { dashboard, selection ->
                selections += selection
                Outcome.Success(resolved(dashboard, ResolvedVariable(filters, emptyList(), none)))
            }
            val viewModel = screens.open(start = DashboardStart(selection = VariableSelection(mapOf("groups" to NODE))))

            viewModel.variables.choose(VariableKey("filters"), none)
            settle()

            assertEquals(mapOf("filters" to none), selections.last().values)
        }

    private suspend fun keep(selection: VariableSelection) = screens.choices.write(PROFILE, UID, selection)

    private suspend fun kept() = screens.choices.read(PROFILE, UID)
}

private fun lineVariable() =
    queryVariable("attempt", query = "").copy(sourceUid = "loki", queryFields = mapOf("type" to "2"))
