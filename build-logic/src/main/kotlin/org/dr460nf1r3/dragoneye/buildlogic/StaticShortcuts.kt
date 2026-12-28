package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Writes the application ID into the static shortcuts. Android reads the intent of a shortcut with the resources of the
 * system, so it can resolve neither a string of the app nor a placeholder of the manifest there.
 */
@CacheableTask
abstract class StaticShortcuts : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val template: RegularFileProperty

    @get:Input
    abstract val applicationId: Property<String>

    @get:OutputDirectory
    abstract val resources: DirectoryProperty

    @TaskAction
    fun write() {
        val shortcuts = template.get().asFile
        val file = resources.file("xml/${shortcuts.name}").get().asFile
        file.parentFile.mkdirs()
        file.writeText(shortcuts.readText().replace("\${applicationId}", applicationId.get()))
    }
}
