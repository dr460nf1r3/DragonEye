package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ChangelogResourceTest {
    @get:Rule
    val directory: TemporaryFolder = TemporaryFolder()

    @Test
    fun `the APK gets the section of its version`() {
        val changelog = directory.newFile()
        changelog.writeText(
            """
            ## [1.1.0] - 2026-12-27

            - Newer

            ## [1.0.0] - 2026-12-26

            - Older
            """.trimIndent(),
        )

        assertEquals(listOf("- Older"), resourceOf("1.0.0", changelog).lines().filter(String::isNotEmpty))
    }

    @Test
    fun `a build before the first release has an empty text`() {
        assertEquals("", resourceOf("1.0.0", File(directory.root, "missing")))
    }

    private fun resourceOf(
        version: String,
        changelog: File,
    ): String {
        val project = ProjectBuilder.builder().withProjectDir(directory.newFolder()).build()
        val task = project.tasks.register("changelog", ChangelogResource::class.java).get()
        task.script.set(File("../scripts/changelog-section.sh").absoluteFile)
        task.changelog.from(changelog)
        task.version.set(version)
        task.resources.set(directory.newFolder())
        task.write()
        return task.resources
            .file("raw/app_changelog.md")
            .get()
            .asFile
            .readText()
    }
}
