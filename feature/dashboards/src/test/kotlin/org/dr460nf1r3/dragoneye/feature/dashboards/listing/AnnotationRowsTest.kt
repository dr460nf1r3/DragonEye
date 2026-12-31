package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration

private const val TIME = "Mar 10, 2026"
private const val TAGS = "deploy, relay"
private const val AUTHOR = "dragon"
private val NOTE = note("Release 1.2", listOf("deploy", "relay"), author = AUTHOR)

/** Ported from public/app/plugins/panel/annolist/AnnoListPanel.test.tsx of Grafana 13.4.0 (AGPL-3.0-only). */
@RunWith(RobolectricTestRunner::class)
class AnnotationRowsTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ListingAction>()

    @Test
    fun `a list without annotations says so`() {
        show(AnnotationListContent())

        compose.onNodeWithText("No annotations found").assertIsDisplayed()
    }

    @Test
    fun `an annotation has the parts that the panel shows`() {
        val all = AnnotationListContent()
        val options =
            mapOf(
                all to setOf(TIME, TAGS, AUTHOR),
                all.copy(hasTime = false) to setOf(TAGS, AUTHOR),
                all.copy(hasTags = false) to setOf(TIME, AUTHOR),
                all.copy(hasAuthor = false) to setOf(TIME, TAGS),
            )
        val content = mutableStateOf(all)
        compose.setContent { ShownList(AnnotationItems(listOf(Row(NOTE, target = null))), content.value, {}) }

        options.forEach { (option, expected) ->
            content.value = option
            compose.waitForIdle()
            val shown =
                setOf(TIME, TAGS, AUTHOR).filterTo(mutableSetOf()) {
                    compose.onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            assertEquals("$option", expected, shown)
        }
    }

    @Test
    fun `a period has its start and its end`() {
        val maintenance = NOTE.copy(end = NOW + Duration.ofMinutes(90))
        show(AnnotationListContent(), Row(maintenance, target = null))

        compose.onNodeWithText("12:00", substring = true).assertIsDisplayed()
        compose.onNodeWithText("1:30", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the text has no HTML, and an annotation without a text has a name`() {
        show(
            AnnotationListContent(),
            Row(note("<b>Maintenance</b> of the node"), target = null),
            Row(note(""), target = null),
        )
        compose.waitFor(hasText("Maintenance of the node"))

        compose.onNodeWithText("Annotation").assertIsDisplayed()
    }

    @Test
    fun `a touch opens the time and the panel, and an annotation without a time does nothing`() {
        val target = targetOf("node")
        show(AnnotationListContent(), Row(NOTE, target, PanelKey("cpu")), Row(note("Old"), target = null))

        compose.onNodeWithText("Release 1.2").performClick()

        val link = ResolvedLink("Release 1.2", target)
        assertEquals(listOf(ListingAction.OpenLink(link, PanelKey("cpu"))), actions)
        compose.onNodeWithText("Old").assertHasNoClickAction()
    }

    private fun show(
        content: AnnotationListContent,
        vararg rows: Row,
    ) = compose.setContent { ShownList(AnnotationItems(rows.toList()), content, onAction = { actions += it }) }
}
