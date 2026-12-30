package org.dr460nf1r3.dragoneye.lint

import org.junit.Assert.assertEquals
import org.junit.Test

class DragonEyeRuleSetProviderTest {
    @Test
    fun `turns on each rule`() {
        val rules = DragonEyeRuleSetProvider().instance().rules
        val config = checkNotNull(javaClass.getResource("/config/config.yml")).readText()
        val active = Regex("^  ([A-Za-z0-9]+):\n    active: true$", RegexOption.MULTILINE).findAll(config)
        assertEquals(rules.keys.map { it.value }, active.map { it.groupValues[1] }.toList())
    }
}
