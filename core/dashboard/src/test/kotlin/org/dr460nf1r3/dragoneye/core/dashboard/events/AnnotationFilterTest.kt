package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.PanelChoice
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The first test is ported from `packages/scenes/src/querying/layers/annotations/filterAnnotations.test.ts` of Grafana
 * Scenes 9.3.0 (Apache-2.0).
 */
class AnnotationFilterTest {
    @Test
    fun `multiple frames`() {
        val excluded = chosen("excluded", PanelChoice(listOf(1, 2), isExcluding = true))
        val included = chosen("included", PanelChoice(listOf(2), isExcluding = false))

        assertEquals(listOf("included", "included"), listOf(excluded, included).forPanel(2).map { it.text })
    }

    @Test
    fun `a query for selected panels is on no other panel`() {
        val included = listOf(chosen("included", PanelChoice(listOf(2), isExcluding = false)))
        val excluded = listOf(chosen("excluded", PanelChoice(listOf(2), isExcluding = true)))

        assertEquals(emptyList<ChartEvent>(), included.forPanel(3))
        assertEquals(2, excluded.forPanel(3).size)
    }

    @Test
    fun `an annotation of a panel is only on this panel`() {
        val annotations = arrayOf(annotation("one", panelId = 1), annotation("two", panelId = 2), annotation("all"))
        val own = listOf(answer(OWN, *annotations))

        assertEquals(listOf("one", "all"), own.forPanel(1).map { it.text })
        assertEquals(listOf("all"), own.forPanel(null).map { it.text })
    }

    @Test
    fun `an annotation of the organisation can come from a panel of another dashboard`() {
        val tagged = listOf(answer(TAGGED, annotation("other", panelId = 7)))

        assertEquals(listOf("other"), tagged.forPanel(1).map { it.text })
    }

    @Test
    fun `an annotation that two queries find is there one time`() {
        val own = answer(OWN, annotation("own", id = 5), annotation("no ID"))
        val calculated = annotation("no ID").copy(color = "blue")
        val later = calculated.copy(start = calculated.start.plusSeconds(1))
        val tagged = answer(TAGGED, annotation("tagged", id = 5), calculated, later)

        assertEquals(listOf("own", "no ID", "no ID"), listOf(own, tagged).forPanel(1).map { it.text })
        assertEquals(listOf(own.annotations.last(), later), listOf(own, tagged).forPanel(1).drop(1))
    }

    private fun chosen(
        text: String,
        panels: PanelChoice,
    ) = AnnotationAnswer(query(OWN, panels = panels), Outcome.Success(List(2) { annotation(text) }))

    private fun answer(
        source: Source,
        vararg annotations: ChartEvent.Annotation,
    ) = AnnotationAnswer(query(source), Outcome.Success(annotations.toList()))
}
