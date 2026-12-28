package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue.Filtered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ported from `public/app/features/dashboard-scene/serialization/groupByMigration.test.ts` of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class GroupMigrationTest {
    @Test
    fun `does not change variables without a group-by variable`() {
        val variables = variablesOf(adhoc(), """{"type": "constant", "name": "a", "query": "x"}""")

        assertEquals(listOf("adhoc", "a"), variables.map { it.name })
        assertFalse(variables.first().cast<Variable.Filters>().hasGroups)
    }

    @Test
    fun `the group-by variable becomes a part of the filters`() {
        val merged = variablesOf(adhoc(), groupBy()).single().cast<Variable.Filters>()

        assertTrue(merged.hasGroups)
        assertEquals("groupby", merged.oldGroupName)
    }

    @Test
    fun `takes the default labels first and each label one time`() {
        assertEquals(listOf("cpu", "memory"), groupsOf(groupBy(""""current": {"value": ["cpu", "memory"]}""")))
        assertEquals(listOf("cpu"), groupsOf(groupBy(""""current": {"value": "cpu"}""")))
        assertEquals(emptyList<String>(), groupsOf(groupBy(""""current": {"text": "", "value": ""}""")))
        val both = """"defaultValue": {"value": ["disk"]}, "current": {"value": ["cpu", "disk"]}"""
        assertEquals(listOf("disk", "cpu"), groupsOf(groupBy(both)))
    }

    @Test
    fun `keeps the filters`() {
        val filters = """"filters": [{"key": "region", "operator": "=", "value": "us"}]"""
        val merged = variablesOf(adhoc(filters), groupBy(""""current": {"value": ["cpu"]}""")).single()

        val region = LabelFilter(label = "region", operator = Operator.EQUAL, values = listOf("us"))
        assertEquals(Filtered(filters = listOf(region), groups = listOf("cpu")), merged.saved)
    }

    @Test
    fun `drops a group-by variable of another data source`() {
        val variables = variablesOf(adhoc(), groupBy(source = "loki"))

        assertFalse(variables.single().cast<Variable.Filters>().hasGroups)
    }

    private fun groupsOf(groupBy: String) =
        variablesOf(adhoc(), groupBy)
            .single()
            .saved
            .cast<Filtered>()
            .groups

    private fun variablesOf(vararg variables: String): List<Variable> {
        val list = variables.joinToString()
        val answer = """{"dashboard": {"uid": "a", "title": "A", "templating": {"list": [$list]}}}"""
        return DashboardParser(Fixtures.names, hasLoki = true).parse(answer, isStarred = false).value().variables
    }

    private fun adhoc(options: String = """"filters": []""") =
        """{"type": "adhoc", "name": "adhoc", "datasource": {"uid": "prometheus"}, $options}"""

    private fun groupBy(
        options: String = """"current": {}""",
        source: String = "prometheus",
    ) = """{"type": "groupby", "name": "groupby", "datasource": {"uid": "$source"}, $options}"""
}
