package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

private const val TYPE = "org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction.CreateAnnotation"
private const val VALUES = """"values":{"text":"Deployed","tags":["a"],"start":"2026-12-31T12:00:00Z"}"""
private val DRAFT = AnnotationDraft(text = "Deployed", tags = listOf("a"), start = NOW)
private val PANEL =
    NamedTarget.Panel(
        target = AnnotationTarget.OfPanel(dashboardUid = "nodes", panelId = 7),
        dashboard = "Nodes",
        panel = "CPU",
        place = PanelPlace(dashboardUid = "nodes", panel = PanelKey("cpu")),
    )

/** The store of the chats deletes a chat that it cannot read. */
class KeptAnnotationTest {
    private val kind = KeptKind(name = "chat", version = 1, serializer = Suggestion.serializer())

    /** The texts are from a version in which each new annotation had a panel. */
    @Test
    fun `a suggestion of an older version is still readable`() {
        val target = """"dashboardUid":"nodes","dashboard":"Nodes","panelId":7,"panel":"CPU""""
        val place = """"place":{"dashboardUid":"nodes","panel":"cpu"}"""

        assertEquals(suggestion(PANEL), kind.decode(kept("$target,$VALUES,$place")))
        assertEquals(suggestion(PANEL.copy(place = null)), kind.decode(kept("$target,$VALUES")))
    }

    @Test
    fun `each target comes back from the store`() {
        val targets =
            listOf(
                PANEL,
                PANEL.copy(place = null),
                NamedTarget.Dashboard(AnnotationTarget.OfDashboard("nodes"), "Nodes"),
                NamedTarget.Organisation,
            )

        assertEquals(targets.map(::suggestion), targets.map { kind.decode(kind.encode(suggestion(it))) })
    }

    /** The app must not write an annotation somewhere else than the card said. */
    @Test
    fun `a part of a target is an error and no other target`() {
        listOf(
            """"panelId":7,"panel":"CPU"""",
            """"dashboardUid":"nodes"""",
            """"dashboardUid":"nodes","dashboard":"Nodes","panelId":7""",
        ).forEach { part ->
            assertThrows(part, IllegalArgumentException::class.java) { kind.decode(kept("$part,$VALUES")) }
        }
    }

    private fun suggestion(target: NamedTarget) =
        Suggestion(id = SuggestionId(1), action = SuggestedAction.CreateAnnotation(target, DRAFT), checkedAt = NOW)

    private fun kept(action: String) =
        """{"id":1,"action":{"type":"$TYPE",$action},"checkedAt":"2026-12-31T12:00:00Z"}"""
}
