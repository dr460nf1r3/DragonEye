package org.dr460nf1r3.dragoneye.data.github

import org.junit.rules.ExternalResource

internal class CloseRule(
    private val resource: AutoCloseable,
) : ExternalResource() {
    override fun after() {
        resource.close()
    }
}
