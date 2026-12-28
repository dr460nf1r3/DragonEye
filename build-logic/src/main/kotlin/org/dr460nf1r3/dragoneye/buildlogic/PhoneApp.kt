package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.Project

private const val SCRIPT = "app/build.gradle.kts"

/** The Data Layer connects two apps only if they have the same application ID, and one release has one version. */
internal data class PhoneApp(
    val applicationId: String,
    val versionName: String,
)

/** The script of the phone app is the only place of these values, which scripts/release.sh also reads and writes. */
internal fun Project.phoneApp(): PhoneApp {
    val script = isolated.rootProject.projectDirectory.file(SCRIPT)
    return phoneAppIn(providers.fileContents(script).asText.get())
}

internal fun phoneAppIn(script: String): PhoneApp =
    PhoneApp(applicationId = script.valueOf("applicationId"), versionName = script.valueOf("versionName"))

private fun String.valueOf(name: String): String {
    val values = Regex("""(?m)^\s*$name = "([^"]*)"$""").findAll(this).map { it.groupValues[1] }.toList()
    return checkNotNull(values.singleOrNull()) { "$SCRIPT must have exactly one line $name = \"...\"" }
}
