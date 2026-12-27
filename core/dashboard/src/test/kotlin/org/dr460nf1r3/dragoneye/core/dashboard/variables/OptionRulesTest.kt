package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

class OptionRulesTest {
    private val hosts = listOf("web-10:9100", "Web-2:9100", "db-1:5432", "api")

    @Test
    fun `filters by a regular expression with and without slashes`() {
        assertEquals(listOf("web-10:9100", "Web-2:9100"), optionsWith(regex = "/.*:9.*/"))
        assertEquals(listOf("web-10:9100", "Web-2:9100"), optionsWith(regex = "/web/i"))
        assertEquals(listOf("api"), optionsWith(regex = "a.*"))
    }

    @Test
    fun `takes the first group as the option and gives each option one time`() {
        assertEquals(listOf("9100", "5432"), optionsWith(regex = "/:(.*)/"))
    }

    @Test
    fun `takes each match of a global expression`() {
        assertEquals(listOf("a", "b"), optionsWith(regex = "/(\\w)=/g", values = listOf("a=1,b=2")))
    }

    @Test
    fun `takes the named groups as the text and the value`() {
        val options = resolveOptions("/(?<text>.+):(?<value>.+)/", listOf("db:5432"), UNSORTED)

        assertEquals(listOf(VariableOption(text = "db", value = "5432")), options)
    }

    @Test
    fun `an expression that is not valid gives no options`() {
        assertEquals(emptyList<String>(), optionsWith(regex = "/(/"))
    }

    @Test
    fun `sorts as Grafana does`() {
        val expected =
            mapOf(
                Order.NONE to hosts,
                Order.ALPHABETICAL to listOf("Web-2:9100", "api", "db-1:5432", "web-10:9100"),
                Order.ALPHABETICAL_IGNORE_CASE to listOf("api", "db-1:5432", "web-10:9100", "Web-2:9100"),
                Order.NUMERICAL to listOf("api", "db-1:5432", "Web-2:9100", "web-10:9100"),
                Order.NATURAL to listOf("api", "db-1:5432", "Web-2:9100", "web-10:9100"),
            )

        assertEquals(expected, expected.mapValues { (order, _) -> optionsWith(sort = Variable.Sort(order, false)) })
    }

    @Test
    fun `sorts in the opposite direction`() {
        val sort = Variable.Sort(Order.ALPHABETICAL, isDescending = true)

        assertEquals(listOf("web-10:9100", "db-1:5432", "api", "Web-2:9100"), optionsWith(sort = sort))
    }

    private fun optionsWith(
        regex: String? = null,
        values: List<String> = hosts,
        sort: Variable.Sort = UNSORTED,
    ) = resolveOptions(regex, values, sort).map { it.value }

    private fun resolveOptions(
        regex: String?,
        values: List<String>,
        sort: Variable.Sort,
    ): List<VariableOption> {
        var options = emptyList<VariableOption>()
        runTest {
            val bench = EngineBench(this)
            bench.labels.answer = { Outcome.Success(values) }
            val variable = queryVariable(name = "host", query = "label_values(host)", regex = regex, sort = sort)
            options = bench.resolve(dashboard(variables = listOf(variable))).variables.flatMap { it.options }
        }
        return options
    }
}
