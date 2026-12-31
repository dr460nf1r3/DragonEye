package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.junit.Assert.assertEquals
import org.junit.Test

class ShownValuesTest {
    @Test
    fun `has the text of each value under the name that a query uses, and nothing hidden`() {
        val filters =
            VariableValue.Filtered(
                filters =
                    listOf(
                        LabelFilter("job", Operator.ONE_OF, listOf("node", "web")),
                        LabelFilter("zone", Operator.NOT_EQUAL, listOf("test")),
                    ),
                groups = listOf("instance"),
            )
        val disks = listOf(VariableOption(text = "Root", value = "/"), VariableOption(text = "Home", value = "/home"))
        val values =
            listOf(
                resolved("host", VariableValue.All),
                resolved("disk", VariableValue.Chosen(disks)),
                resolved("filters", filters),
                resolved("secret", VariableValue.All, isHidden = true),
            ).shownValues()

        val expected =
            mapOf(
                "host" to "All",
                "disk" to "Root + Home",
                "filters" to "job = node | web, zone != test, by instance",
            )
        assertEquals(expected, values)
    }

    private fun resolved(
        name: String,
        value: VariableValue,
        isHidden: Boolean = false,
    ) = ResolvedVariable(
        variable = Variable.Textbox(name = name, label = "Label", saved = null, isHidden = isHidden),
        options = emptyList(),
        value = value,
    )
}
