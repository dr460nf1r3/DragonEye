package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Test

class TestPresenceTest {
    private val testClasses =
        Konsist
            .scopeFromTest()
            .classes()
            .map { it.name }
            .toSet()

    @Test
    fun `each view model and each parser has a test`() {
        productionFiles.flatMap { it.classes() }.assertNone("Add a test class with the suffix Test") {
            (it.name.endsWith("ViewModel") || it.name.endsWith("Parser")) && "${it.name}Test" !in testClasses
        }
    }
}
