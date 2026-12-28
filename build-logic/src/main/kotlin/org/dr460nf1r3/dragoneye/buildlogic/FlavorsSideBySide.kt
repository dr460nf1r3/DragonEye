package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

// The relay, the Firebase project of its owner and the F-Droid repository know the flavors by these IDs.
private const val FULL = "org.dr460nf1r3.dragoneye"
private const val FOSS = "org.dr460nf1r3.dragoneye.foss"

// An OIDC provider has one entry for both flavors. The flavor that did not start the login refuses the redirect.
private const val LOGIN_REDIRECT = "data org.dr460nf1r3.dragoneye"

/** Fails if one phone cannot have both flavors, or if a flavor can install applications. */
abstract class FlavorsSideBySide : DefaultTask() {
    /** The merged manifest of each flavor. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifests: ListProperty<RegularFile>

    @TaskAction
    fun check() {
        val problems = problemsOf(*manifests.get().map { it.asFile }.toTypedArray())
        check(problems.isEmpty()) { "Change the manifests of the flavors: ${problems.joinToString()}" }
    }
}

internal fun problemsOf(vararg files: File): List<String> {
    val manifests = files.map(::MergedManifest).sortedBy { it.applicationId }
    val ids = manifests.map { it.applicationId }
    val shared = manifests.map { it.names }.reduce { first, second -> first intersect second } - LOGIN_REDIRECT
    return listOfNotNull("the application IDs are $ids, not [$FULL, $FOSS]".takeIf { ids != listOf(FULL, FOSS) }) +
        shared.sorted().map { "both flavors have the $it" } +
        manifests.filter { it.isInstaller }.map { "${it.applicationId} can install applications" }
}
