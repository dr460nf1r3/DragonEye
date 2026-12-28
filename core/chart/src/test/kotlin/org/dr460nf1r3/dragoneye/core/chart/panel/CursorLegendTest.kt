package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CursorLegendTest {
    @get:Rule
    val compose = createComposeRule()

    private var cursor by mutableStateOf<Long?>(null)

    @Test
    fun `a screen reader says the values and the states of each new place, also if the title is the same`() {
        val rows =
            StableList(
                List(12) { index ->
                    CursorRow("disk-$index") { place ->
                        val state = if (index == 0) Severity.CRITICAL else Severity.OK
                        CursorValue("${place ?: 0}%", LegendItem("disk-$index", ChartColor.Meaning(state)))
                    }
                },
            )
        compose.setContent {
            Themed { CursorValues(title = "web-1", rows = rows, cursor = cursor, events = StableList(emptyList())) }
        }
        assertEquals(null, said())

        cursor = 41
        compose.waitForIdle()
        val first = checkNotNull(said())
        assertEquals("web-1. disk-0: 41%, state critical, disk-1: 41%, state OK", first.substringBefore(", disk-2"))
        assertEquals("+2 more", first.substringAfterLast(", "))

        cursor = 42
        compose.waitForIdle()
        assertEquals(first.replace(oldValue = "41%", newValue = "42%"), said())
    }

    private fun said(): String? =
        compose
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.ContentDescription)
            ?.single()
}
