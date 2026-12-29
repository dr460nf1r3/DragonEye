package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from the tests of parseFlags in packages/grafana-data/src/text/text.test.ts of Grafana 13.4.0 (Apache-2.0).
 * Grafana always adds the flag `g`, which changes nothing for a condition.
 */
class InlineFlagsTest {
    @Test
    fun `puts the flags behind the pattern`() {
        val expected =
            mapOf(
                "" to "//",
                "(?is)" to "//is",
                "foo" to "/foo/",
                "(?i)foo" to "/foo/i",
                "(?ims)foo" to "/foo/ims",
                "(?i)(?-i)foo" to "/foo/",
                "(?i-i)foo" to "/foo/",
                "(?is)(?-ims)foo" to "/foo/",
                "(?i)(?-i)(?i)foo" to "/foo/i",
            )

        assertEquals(expected, expected.mapValues { (pattern, _) -> slashedPattern(pattern) })
    }
}
