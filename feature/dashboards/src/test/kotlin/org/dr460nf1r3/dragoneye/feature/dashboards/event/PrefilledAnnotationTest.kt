package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.AnnotationContent
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.panelScreen
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites.End
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val ORIGIN = FormOrigin("card")

/** The form of an annotation with values from another screen. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class PrefilledAnnotationTest {
    @get:Rule
    val compose = createComposeRule()

    private val key = PanelKey("cpu")
    private val screens = annotatedScreens()
    private val editor = screens.editor
    private val ends = screens.prefilled.ends
    private val draft = OWN.toDraft().copy(text = "Restarted")

    @Test
    fun `a new annotation has the values, and their place learns of the save`() {
        open(AnnotationContent(draft))
        compose.onNodeWithText("Text").assertTextContains("Restarted")
        assertEquals(emptyList<End>(), ends)

        save()

        assertEquals(listOf(draft), editor.annotations.values.toList())
        assertEquals(listOf(AnnotationTarget.OfPanel(UID, PANEL_ID)), editor.targets)
        assertEquals(listOf(End(ORIGIN, isSaved = true)), ends)
    }

    @Test
    fun `a change writes only what differs from Grafana`() {
        val before = OWN.toDraft()
        editor.annotations[1] = before.copy(tags = listOf("of another person"))
        open(AnnotationContent(draft = draft, id = 1, before = before))

        save()

        assertEquals(draft.copy(tags = listOf("of another person")), editor.annotations.getValue(1))
        assertEquals(listOf(End(ORIGIN, isSaved = true)), ends)
    }

    @Test
    fun `neither a failure nor a closed form is a save for their place`() {
        editor.error = StackError.Unreachable
        val viewModel = open(AnnotationContent(draft))
        save()
        viewModel.annotations.handle(AnnotationAction.Close)
        compose.settle()

        compose.onNodeWithText("Text").assertDoesNotExist()
        assertEquals(listOf(End(ORIGIN, error = StackError.Unreachable)), ends)
    }

    @Test
    fun `a change that their place sent before is not sent again, and the form says why`() {
        screens.prefilled.isSentBefore = true
        open(AnnotationContent(draft))

        save()

        compose.onNodeWithText("Change already sent").assertExists()
        assertEquals(0, editor.annotations.size)
    }

    @Test
    fun `another annotation of the same panel is not theirs`() {
        val viewModel = open(AnnotationContent(draft))
        viewModel.annotations.handle(AnnotationAction.Close)
        viewModel.annotations.handle(AnnotationAction.Add(start = draft.start, end = null))
        compose.settle()
        compose.onNodeWithText("Text").performTextReplacement("Something else")

        save()

        val annotation = editor.annotations.values.single()
        assertEquals("Something else", annotation.text)
        assertEquals(emptyList<End>(), ends)
    }

    @Test
    fun `the form does not open again after the end of the process`() {
        val saved = SavedStateHandle()
        open(AnnotationContent(draft), saved)

        val restored = screens.panel(key.value, saved, prefill = Prefill(AnnotationContent(draft), ORIGIN))
        compose.settle()

        assertNull(restored.annotations.state.value.sheet)
    }

    private fun save() {
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.settle()
    }

    private fun open(
        content: AnnotationContent,
        saved: SavedStateHandle = SavedStateHandle(),
    ): FullScreenPanelViewModel {
        val prefill = Prefill(content, ORIGIN)
        val viewModel = screens.panel(key.value, saved, prefill = prefill)
        val screen = panelScreen(panel = key, viewModel = viewModel, prefill = prefill)
        compose.setContent { Themed { screen() } }
        compose.settle()
        return viewModel
    }
}
