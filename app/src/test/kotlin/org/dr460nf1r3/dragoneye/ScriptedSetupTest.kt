package org.dr460nf1r3.dragoneye

import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The end-to-end test and the recording of the baseline profile run late and on an emulator. This does their steps
 * until the login in the real activity, so a changed screen fails here.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
class ScriptedSetupTest(
    private val script: String,
) {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }

    @Test
    fun `finds each step on the screens`() = runSteps()

    @Test
    @Config(qualifiers = "de-w320dp-h470dp")
    fun `finds each step in German and in a low window`() = runSteps()

    private fun runSteps() {
        val steps = STEP.findAll(File("..", script).readText()).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals("login_submit", steps.last().second)
        steps.forEach { (action, tag) ->
            val isLast = tag == steps.last().second
            app.waitFor(hasTestTag(tag), "no element has the tag $tag")
            val node = compose.onNodeWithTag(tag).performScrollTo()
            assertEquals("The emulator does not see the tag", tag, seenByEmulator(tag)?.viewIdResourceName)
            when {
                isLast -> node.assertIsEnabled()
                action == "write" -> writeWithFocus(tag, node)
                else -> node.performClick()
            }
        }
    }

    private fun writeWithFocus(
        tag: String,
        field: SemanticsNodeInteraction,
    ) {
        field.performTextInput(if (tag.endsWith("url")) "https://grafana.example" else "x")
        assertEquals(
            "The script types only into a field with the focus, and $tag has none",
            true,
            seenByEmulator(tag)?.isFocused,
        )
    }

    private fun seenByEmulator(tag: String): AccessibilityNodeInfo? {
        val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
        val view = (checkNotNull(node.root) as ViewRootForTest).view
        return view.accessibilityNodeProvider.createAccessibilityNodeInfo(node.id)
    }

    companion object {
        private val STEP = Regex("""\b(tap|write)(?:_tag |Tag\(")(\w+)""")

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun scripts(): List<String> =
            listOf(
                "scripts/e2e.sh",
                "testing/baselineprofile/src/main/kotlin/org/dr460nf1r3/dragoneye/testing/baselineprofile/" +
                    "BaselineProfileGenerator.kt",
            )
    }
}
