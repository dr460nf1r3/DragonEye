package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites.End
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val ORIGIN = FormOrigin("card")
private val VALUES = SilenceFormKey.Values(matchers = listOf(NODES), minutes = 90, comment = "Disk swap")

/** The form of a silence with values from another screen. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class PrefilledSilenceTest {
    @get:Rule
    val compose = createComposeRule()

    private val screens = ScreenEnvironment()
    private val silences = screens.silences
    private val ends = screens.prefilled.ends

    @Test
    fun `a new silence has the values, and their place learns of the save`() {
        show(VALUES)
        compose.onNodeWithText("Value").performScrollTo().assertTextContains("node.*")
        compose.onNodeWithText("Comment").performScrollTo().assertTextContains("Disk swap")
        assertEquals(emptyList<End>(), ends)

        tap("Silence")

        val saved = silences.saved.single()
        assertEquals(listOf(NODES) to "Disk swap", saved.matchers to saved.comment)
        assertEquals("Dragon" to NOW.plusSeconds(90 * 60), saved.creator to saved.end)
        assertEquals(listOf(End(ORIGIN, isSaved = true)), ends)
    }

    @Test
    fun `a refused save is no save for their place`() {
        val error = StackError.Forbidden(reason = null)
        silences.error = error
        show(VALUES)

        tap("Silence")

        assertEquals(listOf(End(ORIGIN, error = error)), ends)
    }

    @Test
    fun `a change that their place sent before is not sent again, and the form says why`() {
        screens.prefilled.isSentBefore = true
        show(VALUES)

        tap("Silence")

        compose.onNodeWithText("This change is on its way or was sent before", substring = true).assertExists()
        assertEquals(0, silences.saved.size)
    }

    @Test
    fun `many alerts need the second confirmation, and only then it is a save`() {
        screens.source.alerts += List(11) { alert("DiskFull", instance = "node-$it") }
        val viewModel = show(VALUES)

        tap("Silence")
        assertEquals(0 to listOf(End(ORIGIN)), silences.saved.size to ends)
        viewModel.confirm()
        compose.waitForIdle()

        assertEquals(1 to listOf(End(ORIGIN), End(ORIGIN, isSaved = true)), silences.saved.size to ends)
    }

    @Test
    fun `the form checks the values`() {
        val viewModel = show(VALUES.copy(matchers = listOf(NODES.copy(value = ".*"))))

        tap("Silence")

        assertEquals(setOf(SilenceProblem.MATCHES_EVERYTHING), viewModel.editing().problems)
        assertEquals(0 to emptyList<End>(), silences.saved.size to ends)
    }

    @Test
    fun `a longer end keeps the rest of the silence`() {
        silences.silences += silence("one")
        val end = NOW + HOUR.multipliedBy(3)
        val viewModel = show(SilenceFormKey.Values(end = end), id = "one")
        assertEquals(false to null, viewModel.editing().run { isNew to form.minutes })

        tap("Save changes")

        assertEquals(silence("one").toDraft().copy(end = end), silences.saved.single())
    }

    @Test
    fun `without a new end, a changed silence keeps its own`() {
        silences.silences += silence("one")

        val form = show(SilenceFormKey.Values(comment = "Longer work"), id = "one").editing().form

        assertEquals(silence("one").end to "Longer work", form.end to form.comment)
    }

    @Test
    fun `the duration of a new silence is chosen`() {
        assertEquals(90, show(VALUES).editing().form.minutes)
    }

    @Test
    fun `a silence that starts later ends as long after now as the values say`() {
        val soon = silence("soon", state = SilenceState.PENDING).copy(start = NOW + HOUR)
        silences.silences += soon

        val form = show(VALUES, id = "soon").editing().form

        assertEquals(NOW + HOUR to NOW.plusSeconds(90 * 60), form.start to form.end)
        assertEquals(null, form.minutes)
    }

    @Test
    fun `a silence that ended in the meantime becomes a new one with the values`() {
        silences.silences += EXPIRED

        val editing = show(VALUES, id = EXPIRED.id.value).editing()

        assertEquals(true to listOf(NODES), editing.isNew to editing.form.matchers)
    }

    private fun tap(button: String) {
        compose.onNodeWithText(button).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun show(
        values: SilenceFormKey.Values,
        id: String? = null,
    ): SilenceFormViewModel {
        val key = SilenceFormKey(silence = id, prefill = Prefill(values, ORIGIN))
        val viewModel = screens.form(key)
        compose.setContent {
            Themed {
                SilenceFormRoute(
                    key = key,
                    onBack = {},
                    onSignIn = {},
                    onOpenAlert = {},
                    onSaveTemplate = {},
                    viewModel = viewModel,
                )
            }
        }
        compose.waitForIdle()
        return viewModel
    }

    private fun SilenceFormViewModel.editing() = state.value as SilenceFormState.Editing
}
