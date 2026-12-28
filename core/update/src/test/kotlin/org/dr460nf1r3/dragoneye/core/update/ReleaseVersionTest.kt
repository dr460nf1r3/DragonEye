package org.dr460nf1r3.dragoneye.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseVersionTest {
    @Test
    fun `compares the numbers and not the text`() {
        val sorted = listOf("0.9.9", "0.10.0", "1.0.0", "1.0.2", "1.0.10", "2.0.0").map(::versionOf)

        assertEquals(sorted, sorted.shuffled().sorted())
    }

    @Test
    fun `reads only a version that a release can have`() {
        assertEquals(ReleaseVersion(major = 1, minor = 20, patch = 3), ReleaseVersion.parse("1.20.3"))
        assertEquals("1.20.3", versionOf("1.20.3").toString())
        val refused =
            listOf(
                "",
                "1.2",
                "1.2.3.4",
                "v1.2.3",
                "1.2.3-beta",
                "1.100.0",
                "1.0.100",
                "01.2.3",
                "1.02.3",
                "123456.0.0",
                "-1.0.0",
                " 1.2.3",
                "1.2.3\n",
                "1.2.3/../../evil",
                "١.٢.٣",
            )
        assertEquals(emptyList<String>(), refused.filter { ReleaseVersion.parse(it) != null })
    }

    @Test
    fun `knows whether another version can be between two versions`() {
        val installed = versionOf("1.2.3")

        listOf("1.2.4", "1.3.0", "2.0.0").forEach { assertTrue(it, versionOf(it).isNextAfter(installed)) }
        listOf("1.2.5", "1.3.1", "1.4.0", "2.1.0", "3.0.0", "1.2.3", "1.2.2").forEach {
            assertFalse(it, versionOf(it).isNextAfter(installed))
        }
    }

    @Test
    fun `the page of a version belongs to this project`() {
        val version = ReleaseVersion(major = 1, minor = 3, patch = 0)

        assertEquals("https://github.com/dr460nf1r3/dragoneye/releases/tag/1.3.0", version.page)
    }
}
