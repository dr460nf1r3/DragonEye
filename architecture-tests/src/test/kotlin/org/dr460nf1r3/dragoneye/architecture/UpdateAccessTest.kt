package org.dr460nf1r3.dragoneye.architecture

import org.junit.Test

/** The user agrees to one request to GitHub, so only one place can send one. */
class UpdateAccessTest {
    @Test
    fun `only data github knows the API of GitHub`() {
        productionFiles.assertNone("Ask for a release with ReleaseSource") {
            it.gradlePath != ":data:github" && "api.github.com" in it.text
        }
    }
}
