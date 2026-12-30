package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val NAME = "Dep\u202Eloy"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1600dp")
class AnnotationSwitchesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the names and the tags of the dashboard cannot turn the text around them`() {
        val actions = mutableListOf<EventAction>()
        val tagged = Source.Tagged(tags = listOf("w\u202Eeb", "db"), isAnyEnough = true, limit = 100)
        val settings =
            EventSettings(
                queries = listOf(annotationQuery(NAME, tagged)),
                hasAlertStates = true,
                notices =
                    listOf(
                        EventNotice.Unsupported(NAME),
                        EventNotice.Limited(NAME, limit = 100),
                        EventNotice.Unfiltered(NAME),
                        EventNotice.Failed(NAME, StackError.Unreachable),
                    ),
            )
        compose.setContent { Themed { AnnotationSwitches(settings, onAction = { actions += it }, onClose = {}) } }

        compose.onAllNodesWithText("\u202E", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Deploy", substring = true).assertCountEquals(5)
        compose.onNodeWithText("web, db", substring = true).performClick()

        assertEquals(listOf(EventAction.SwitchQuery(NAME, isOn = false)), actions)
    }
}
