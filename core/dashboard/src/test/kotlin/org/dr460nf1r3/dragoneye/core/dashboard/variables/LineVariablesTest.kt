package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.junit.Assert.assertEquals
import org.junit.Test

class LineVariablesTest {
    private val label = queryVariable("job", query = "").copy(queryFields = mapOf("type" to "1", "label" to "job"))
    private val field = label.copy(name = "user", queryFields = mapOf("type" to "2", "label" to "user"))

    @Test
    fun `finds the variable of a field in the lines, also in a row`() {
        val row = rowOf().copy(variables = listOf(field))

        val found =
            listOf(
                dashboard(variables = listOf(label)),
                dashboard(variables = listOf(label, field)),
                dashboard(row, variables = listOf(label)),
            ).map { it.hasLineVariables }

        assertEquals(listOf(false, true, true), found)
    }
}
