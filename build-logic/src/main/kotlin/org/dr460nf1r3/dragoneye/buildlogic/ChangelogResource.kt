package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import javax.inject.Inject

/** Puts the changes of the version into the APK, with the script that also gives them to GitHub and to F-Droid. */
@CacheableTask
abstract class ChangelogResource
    @Inject
    constructor(
        private val processes: ExecOperations,
    ) : DefaultTask() {
        @get:InputFile
        @get:PathSensitive(PathSensitivity.NONE)
        abstract val script: RegularFileProperty

        /** The file does not exist before the first release. */
        @get:InputFiles
        @get:PathSensitive(PathSensitivity.NONE)
        abstract val changelog: ConfigurableFileCollection

        @get:Input
        abstract val version: Property<String>

        @get:OutputDirectory
        abstract val resources: DirectoryProperty

        @TaskAction
        fun write() {
            val file = resources.file("raw/app_changelog.md").get().asFile
            file.parentFile.mkdirs()
            file.outputStream().use { text ->
                processes.exec {
                    val arguments = listOf(script.get(), changelog.singleFile, version.get(), "--or-nothing")
                    commandLine(listOf("bash") + arguments)
                    standardOutput = text
                }
            }
        }
    }
