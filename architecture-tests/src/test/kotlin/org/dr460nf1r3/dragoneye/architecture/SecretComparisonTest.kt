package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A comparison with `==` ends at the first wrong character, and its time tells an attacker how much is correct. No unit
 * test can measure this reliably, so this one reads the source.
 */
class SecretComparisonTest {
    @Test
    fun `the relay compares its secrets in constant time`() {
        val secret = filesIn(RELAY).flatMap { it.classes() }.single { it.name == "SharedSecret" }
        val comparisons = COMPARISON.findAll(secret.text).map(MatchResult::value).toList()

        assertEquals("Compare the secrets only with MessageDigest", listOf("MessageDigest.isEqual("), comparisons)
    }

    private companion object {
        val COMPARISON = Regex("""[=!]==?(?!=)|[\w.]*\b\w*([eE]quals?|compareTo|startsWith|endsWith|matches)\(""")
    }
}
