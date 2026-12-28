package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from the cases on the address in `packages/scenes/src/variables/adhoc/AdHocFiltersVariable.test.tsx` of
 * Grafana Scenes 9.3.0 (Apache-2.0).
 */
class FilterAddressTest {
    @Test
    fun `writes and reads a filter`() {
        val expected =
            mapOf(
                "key1|=|valUrl" to filter("key1", Operator.EQUAL, "valUrl"),
                "keyUrl|=~|urlVal" to filter("keyUrl", Operator.MATCHES, "urlVal"),
                "new__gfp__key|=|new__gfp__value" to filter("new|key", Operator.EQUAL, "new|value"),
                "new__gfc__key|!=|new__gfc__value" to filter("new,key", Operator.NOT_EQUAL, "new,value"),
                "new__gfh__key|=|new__gfh__value" to filter("new#key", Operator.EQUAL, "new#value"),
                "env|=__gfp__|a|b" to filter("env", Operator.ONE_OF, "a", "b"),
                "env|!=__gfp__|a" to filter("env", Operator.NONE_OF, "a"),
            )

        assertEquals(expected.keys.toList(), expected.values.map(::filterAddress))
        assertEquals(expected.values.toList(), filtersIn(expected.keys.toList()).filters)
    }

    @Test
    fun `drops the texts of a label and the origin of a filter`() {
        val texts = listOf("newKey,New Key|=|newValue,New Value", "env|=|prod#dashboard#restorable")

        val expected = listOf(filter("newKey", Operator.EQUAL, "newValue"), filter("env", Operator.EQUAL, "prod"))
        assertEquals(expected, filtersIn(texts).filters)
    }

    @Test
    fun `reads the labels of a group`() {
        assertEquals(
            VariableValue.Filtered(emptyList(), groups = listOf("job", "a|b")),
            filtersIn(listOf("job|groupBy", "a__gfp__b|groupBy#dashboard#restorable")),
        )
        assertEquals("a__gfp__b|groupBy", groupAddress("a|b"))
    }

    @Test
    fun `ignores a text that is not a complete filter`() {
        val broken = listOf("", "job", "job|=", "job|=|", "|=|node", "job|like|node", "job|groupBy|x")

        assertEquals(VariableValue.Filtered(emptyList()), filtersIn(broken))
    }

    private fun filter(
        label: String,
        operator: Operator,
        vararg values: String,
    ) = LabelFilter(label, operator, values.toList())
}
