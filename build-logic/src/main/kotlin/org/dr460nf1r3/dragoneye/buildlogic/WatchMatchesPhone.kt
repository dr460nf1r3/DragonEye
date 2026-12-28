package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/** The configuration of `app` with the merged release manifest of the flavor `full`. */
internal const val PHONE_MANIFEST = "phoneManifest"

/** Fails if the Data Layer does not connect the two apps, or if a release has two versions. */
abstract class WatchMatchesPhone : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val phone: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val watch: RegularFileProperty

    @TaskAction
    fun check() {
        val differences = differencesOf(phone.singleFile, watch.get().asFile)
        check(differences.isEmpty()) { "Give the watch app what the flavor full has: ${differences.joinToString()}" }
    }
}

internal fun differencesOf(
    phone: File,
    watch: File,
): List<String> {
    val wanted = MergedManifest(phone)
    val found = MergedManifest(watch)
    return listOf(
        Triple("application ID", found.applicationId, wanted.applicationId),
        Triple("version code", found.versionCode, wanted.versionCode),
        Triple("version name", found.versionName, wanted.versionName),
    ).filter { (_, isNow, isWanted) -> isNow != isWanted }
        .map { (name, isNow, isWanted) -> "the $name is $isNow, not $isWanted" }
}
