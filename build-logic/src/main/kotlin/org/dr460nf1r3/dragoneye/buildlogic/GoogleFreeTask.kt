package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction

private val PROPRIETARY =
    listOf(
        "com.google.android.datatransport:",
        "com.google.android.gms:",
        "com.google.android.play:",
        "com.google.firebase:",
    )

/** Fails if the flavor `foss` gets a library of Google that is not free software, also through another library. */
abstract class GoogleFreeTask : DefaultTask() {
    /** Each library in the form `group:name:version`. */
    @get:Input
    abstract val libraries: SetProperty<String>

    @TaskAction
    fun check() {
        val found = proprietaryIn(libraries.get())
        check(libraries.get().isNotEmpty()) { "The flavor foss has no library, so this check does not work" }
        check(found.isEmpty()) { "Only the flavor full can have $found. Use fullImplementation for the module." }
    }
}

internal fun proprietaryIn(libraries: Set<String>): List<String> =
    libraries.filter { library -> PROPRIETARY.any(library::startsWith) }.sorted()
