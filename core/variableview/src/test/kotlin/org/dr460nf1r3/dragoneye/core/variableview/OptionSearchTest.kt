package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionSearchTest {
    private val hosts = listOf("web-1 production", "web-2 test", "db-1 production").map(::option)

    @Test
    fun `the words can be in any order and in any case`() {
        assertEquals(listOf("web-1 production"), hosts.matching(" Production WEB ").map { it.text })
        assertEquals(hosts, hosts.matching(" "))
    }

    @Test
    fun `a text that is no option is a new value`() {
        assertEquals("web-3", hosts.newValue(" web-3 "))
        assertNull(hosts.newValue("web-2 test"))
        assertNull(hosts.newValue("  "))
    }

    @Test
    fun `a value that the server does not give any more is the first choice`() {
        val job = customVariable("job", options = listOf("node", "mysql"), chosen = listOf("gone", "node"))

        assertEquals(listOf("gone", "node", "mysql"), job.choices.map { it.text })
    }

    @Test
    fun `the dashboard can forbid other values`() {
        val open = customVariable("job", listOf("node")).variable as Variable.Custom
        val switch =
            Variable.Switch(name = "s", label = null, isHidden = false, saved = null, onValue = "1", offValue = "0")

        assertTrue(open.isOpenForText)
        assertFalse(open.copy(traits = VariableTraits(hasFreeInput = false)).isOpenForText)
        assertFalse(switch.isOpenForText)
    }
}
