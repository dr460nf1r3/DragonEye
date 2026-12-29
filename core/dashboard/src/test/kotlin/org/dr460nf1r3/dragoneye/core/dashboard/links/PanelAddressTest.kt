package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelAddressTest {
    private val window = TimeWindow(from = "now-3h", to = "now")

    @Test
    fun `the browser shows the panel with the time and the values of the app`() =
        runTest {
            val saved = VariableValue.Chosen(optionsOf("node", "a&b"))
            val job = customVariable(name = "job", options = saved.options, choice = MULTI, saved = saved)
            val resolved =
                EngineBench(this).resolve(dashboard(rowOf(panel("4", repeat = "job")), variables = listOf(job)))
            val copy =
                resolved.rows
                    .single()
                    .panels
                    .last()

            assertEquals(
                "https://stack.example/grafana/d/${resolved.dashboard.uid}" +
                    "?viewPanel=panel-4&from=now-3h&to=now&timezone=browser&var-job=node&var-job=a%26b",
                resolved.addressOf(copy.key, grafanaUrl = "https://stack.example/grafana/", window = window),
            )
        }

    @Test
    fun `a dashboard without variables has only the time in the address`() =
        runTest {
            val resolved = EngineBench(this).resolve(dashboard(rowOf(panel("7"))))

            val query = "viewPanel=panel-7&from=now-3h&to=now&timezone=browser"
            assertEquals(
                "https://stack.example/d/${resolved.dashboard.uid}?$query",
                resolved.addressOf(PanelKey("7"), grafanaUrl = "https://stack.example", window = window),
            )
        }
}
