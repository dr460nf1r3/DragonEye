package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Such a file can turn off a check of Android Lint for a whole module, or for all of them. */
class LintFileTest {
    @Test
    fun `only the known exceptions for Android Lint exist`() {
        val rules =
            File(Konsist.projectRootPath)
                .walk()
                .onEnter { it.name != "build" && !it.name.startsWith(".") }
                .filter { it.name == "lint.xml" }
                .associate { it.pathInProject to it.rules() }

        assertEquals("Correct the code instead", EXCEPTIONS, rules)
    }

    private fun File.rules(): List<String> =
        readLines().map { it.trim() }.filter { line -> RULES.any { line.startsWith(it) } }

    private companion object {
        val RULES = listOf("<issue", "<ignore", "<option")

        const val COMPOSITION_LOCALS =
            "LocalAssistant,LocalContentReport,LocalInputBackground,LocalPanelFailure,LocalPanelLogger," +
                "LocalPictureSpace"

        val EXCEPTIONS =
            mapOf(
                "lint.xml" to
                    listOf(
                        """<issue id="AndroidGradlePluginVersion" severity="ignore" />""",
                        """<issue id="GradleDependency" severity="ignore" />""",
                        """<issue id="NewerVersionAvailable" severity="ignore" />""",
                        """<issue id="MissingTranslation" severity="ignore" />""",
                        """<issue id="ComposeCompositionLocalUsage">""",
                        """<option name="allowed-composition-locals" value="$COMPOSITION_LOCALS" />""",
                    ),
                "wear/phone/lint.xml" to
                    listOf("""<issue id="ExportedService">""", """<ignore path="src/main/AndroidManifest.xml" />"""),
            )
    }
}
