package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

private val EMPTY = AnnotationDraft(text = "", tags = emptyList(), start = NOW, end = null)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class AnnotationFormTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<AnnotationAction>()

    @Test
    fun `an annotation needs a text`() {
        show(EMPTY)
        save()
        compose.onNodeWithText("Enter a text.").assertIsDisplayed()
        assertEquals(emptyList<Any>(), actions)

        compose.onNodeWithText("Text").performTextInput(" Restarted ")
        compose.onNodeWithText("Enter a text.").assertDoesNotExist()
        save()

        assertEquals(EMPTY.copy(text = "Restarted"), saved())
    }

    @Test
    fun `the user writes tags, chooses proposals and removes them`() {
        show(EMPTY.copy(text = "Restarted", tags = listOf("old")), knownTags = listOf("deploy", "database", "web"))
        compose.onNodeWithContentDescription("Remove old").performClick()
        compose.onNodeWithText("Tag").performTextInput("web-1")
        compose.onNodeWithContentDescription("Add tag").performClick()
        compose.onNodeWithText("Tag").performTextInput("dep")
        compose.onNodeWithText("database").assertDoesNotExist()
        compose.onNodeWithText("deploy").performClick()
        compose.onNodeWithText("Tag").performTextInput("night")
        save()

        assertEquals(listOf("web-1", "deploy", "night"), saved().tags)
    }

    @Test
    fun `the switch adds an end after the start and removes it`() {
        show(EMPTY.copy(text = "Restarted"))
        compose.onNodeWithText("Time range").performClick()
        save()
        assertEquals(NOW + Duration.ofMinutes(15), saved().end)

        compose.onNodeWithText("Time range").performScrollTo().performClick()
        save()

        assertEquals(null, saved().end)
    }

    @Test
    fun `an end before the start cannot be saved`() {
        show(EMPTY.copy(text = "Restarted", end = NOW - Duration.ofMinutes(1)))
        compose.onNodeWithText("The end must not be before the start.").performScrollTo().assertIsDisplayed()
        save()

        assertEquals(emptyList<Any>(), actions)
    }

    @Test
    fun `the form of another annotation never gets what the user wrote before the app stopped`() {
        val restoration = StateRestorationTester(compose)
        var form = EventSheet.Form(id = 1, draft = EMPTY.copy(text = "Restarted", tags = listOf("web")))
        restoration.setContent {
            Themed { Form(form) { actions += it } }
        }
        compose.onNodeWithText("Restarted").performTextInput(" it")

        restoration.emulateSavedInstanceStateRestore()
        save()
        assertEquals("Restarted it", saved().text)

        val other = EMPTY.copy(text = "Maintenance", tags = listOf("disk"), end = NOW)
        form = EventSheet.Form(id = 2, draft = other)
        restoration.emulateSavedInstanceStateRestore()
        save()
        assertEquals(other, saved())
    }

    @Test
    fun `nothing can be saved two times`() {
        compose.setContent {
            Themed {
                val form = EventSheet.Form(id = null, draft = EMPTY, change = 1)
                Form(form) { actions += it }
            }
        }

        compose.onNodeWithText("Saving…").assertIsNotEnabled()
    }

    @Test
    fun `only a new annotation cannot be repeated after a lost answer`() {
        var form by mutableStateOf(
            EventSheet.Form(id = null, draft = EMPTY.copy(text = "Restarted"), error = StackError.AnswerLost),
        )
        compose.setContent {
            Themed { Form(form) { actions += it } }
        }
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("before you add it again", substring = true).assertExists()

        form = form.copy(id = 1)

        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onNodeWithText("before you repeat it", substring = true).assertExists()
    }

    private fun show(
        draft: AnnotationDraft,
        knownTags: List<String> = emptyList(),
    ) {
        val form = EventSheet.Form(id = null, draft = draft, knownTags = knownTags)
        compose.setContent {
            Themed { Form(form) { actions += it } }
        }
    }

    private fun save() {
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun saved() = (actions.last() as AnnotationAction.Save).draft
}

@Composable
private fun Form(
    form: EventSheet.Form,
    onAction: (AnnotationAction) -> Unit,
) {
    AnnotationForm(form = form, zone = UTC, onSignIn = {}, onAction = onAction, onClose = {})
}
