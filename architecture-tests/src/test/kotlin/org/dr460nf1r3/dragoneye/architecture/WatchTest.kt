package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val WATCH_APP = ":wear:app"
private const val WIRE = ":core:wear"
private val PROJECT = Regex("""project\("([^"]+)"\)""")
private val ONLY_FOR_TESTS = Regex("""^\s*"?(test|stackTest)""")
private val PATH_OF_THE_WIRE = Regex(""""/(alerts|request)\b""")

/** The watch gets everything from the phone, see section 1 of docs/specs/wear-os.md. */
class WatchTest {
    private val wearFiles = filesIn(":wear:")

    @Test
    fun `the watch has no login and no request of its own`() {
        val modules = modulesOf(WATCH_APP)
        assertTrue("The test found no module of the watch", WIRE in modules)
        val forbidden = modules.filter { it.startsWith(":data:") || it == ":core:auth" || it == ":core:device" }
        assertEquals("Ask the phone with a WatchRequest", emptyList<String>(), forbidden)

        wearFiles.assertNone("Ask the phone with a WatchRequest") {
            it.importsAnyOf("java.net.", "javax.net.", "android.net.http.", "android.webkit.", "android.accounts.")
        }
    }

    @Test
    fun `the phone app has only the phone side, and only in the flavor full`() {
        val lines = buildScripts.getValue(":app").filter { "\":wear:" in it }.map { it.trim() }
        assertEquals("foss has no code of the watch", listOf(""""fullImplementation"(project(":wear:phone"))"""), lines)

        val users = (buildScripts - ":app").filterKeys { !it.startsWith(":wear:") }
        val others = users.filterValues { script -> script.any { "\":wear:" in it } }.keys
        assertEquals("Put a shared part into core:wear", emptySet<String>(), others)
    }

    /** The two apps have an update of their own, so a second format of a message would break one of them. */
    @Test
    fun `only core wear knows the format and the paths of a message`() {
        wearFiles.assertNone("Add the type to core:wear, which has the version of the format") {
            it.importsAnyOf("kotlinx.serialization.")
        }
        productionFiles
            .filterNot { it.gradlePath == WIRE }
            .filter { it.importsAnyOf("org.dr460nf1r3.dragoneye.core.wear.") }
            .assertNone("Use WatchPaths") { PATH_OF_THE_WIRE.containsMatchIn(it.text) }
    }

    @Test
    fun `the watch app does not ask for the network`() {
        val manifests =
            File(Konsist.projectRootPath, "wear")
                .walk()
                .onEnter { it.name != "build" && it.name != "phone" }
                .filter { it.name == "AndroidManifest.xml" }
                .toList()
        assertTrue("The test found no manifest", manifests.isNotEmpty())
        val asking = manifests.filter { "android.permission.INTERNET" in it.readText() }.map { it.path }
        assertEquals("Ask the phone with a WatchRequest", emptyList<String>(), asking)
    }

    /** The Data Layer only connects apps with the same signature, and scripts/sign-release.sh gives both the same one. */
    @Test
    fun `no build script signs an app`() {
        val scripts =
            File(Konsist.projectRootPath)
                .walk()
                .onEnter { it.name != "build" && !it.name.startsWith(".") }
                .filter { it.name.endsWith(".gradle.kts") }
                .toList()
        assertTrue("The test found no convention", scripts.any { it.name == "dragoneye.wear.application.gradle.kts" })
        val signing = scripts.filter { "signingConfig" in it.readText() }.map { it.pathInProject }
        assertEquals("Leave the key to scripts/sign-release.sh", emptyList<String>(), signing)
    }

    private fun modulesOf(
        module: String,
        known: Set<String> = emptySet(),
    ): Set<String> =
        if (module in known) {
            known
        } else {
            val lines = buildScripts[module].orEmpty().filterNot(ONLY_FOR_TESTS::containsMatchIn)
            val uses = lines.flatMap { line -> PROJECT.findAll(line).map { it.groupValues[1] } }
            uses.fold(known + module) { found, next -> modulesOf(next, found) }
        }
}
