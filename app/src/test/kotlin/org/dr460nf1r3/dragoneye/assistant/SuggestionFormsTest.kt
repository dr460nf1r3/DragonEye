package org.dr460nf1r3.dragoneye.assistant

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.NamedTarget
import org.dr460nf1r3.dragoneye.core.assistant.suggest.PanelPlace
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.assistant.chat.SuggestionForm
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.AnnotationContent
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

private val FORM = SuggestionForm(ChatId("a/b"), SuggestionId(3))
private val ORIGIN = FormOrigin("3/a/b")
private val BEGIN = Instant.parse("2026-12-27T12:00:00Z")
private val MATCHERS = listOf(LabelMatcher(name = "alertname", value = "DiskFull"))
private val SILENCE =
    Silence(
        id = SilenceId("s1"),
        matchers = MATCHERS,
        start = BEGIN,
        end = BEGIN.plusSeconds(3600),
        creator = "Dragon",
        comment = "Disk swap",
        annotations = emptyMap(),
        state = SilenceState.ACTIVE,
    )
private val OLD = AnnotationDraft(text = "Old", tags = listOf("a"), start = BEGIN)
private val NEW = OLD.copy(text = "New")
private val PLACE = PanelPlace(dashboardUid = "node", panel = PanelKey("1"))

class SuggestionFormsTest {
    @Test
    fun `a new silence counts from the moment when its form opens`() {
        val values = SilenceFormKey.Values(matchers = MATCHERS, minutes = 90, comment = "Disk swap")
        val create = SuggestedAction.CreateSilence(matchers = MATCHERS, minutes = 90, comment = "Disk swap")
        val acknowledge =
            SuggestedAction.Acknowledge(
                alerts = listOf("DiskFull"),
                matchers = MATCHERS,
                minutes = 90,
                comment = "Disk swap",
            )

        assertEquals(SilenceFormKey(prefill = Prefill(values, ORIGIN)), opened(create))
        assertEquals(SilenceFormKey(prefill = Prefill(values, ORIGIN)), opened(acknowledge))
    }

    @Test
    fun `an extension counts from the end of its silence, and a change keeps the end`() {
        val change =
            SuggestedAction.ChangeSilence(before = SILENCE, matchers = MATCHERS, minutes = null, comment = "Longer")
        val extended = SilenceFormKey.Values(end = BEGIN.plusSeconds(2 * 3600))
        val changed = SilenceFormKey.Values(matchers = MATCHERS, comment = "Longer")

        assertEquals(
            SilenceFormKey(silence = "s1", prefill = Prefill(extended, ORIGIN)),
            opened(SuggestedAction.ExtendSilence(SILENCE, minutes = 60)),
        )
        assertEquals(SilenceFormKey(silence = "s1", prefill = Prefill(changed, ORIGIN)), opened(change))
    }

    @Test
    fun `an annotation opens over its panel`() {
        val create =
            SuggestedAction.CreateAnnotation(
                target =
                    NamedTarget.Panel(
                        target = AnnotationTarget.OfPanel(dashboardUid = "node", panelId = 1),
                        dashboard = "Node",
                        panel = "CPU",
                        place = PLACE,
                    ),
                values = NEW,
            )
        val change = SuggestedAction.ChangeAnnotation(id = 4, before = OLD, after = NEW, place = PLACE)

        assertEquals(panelWith(AnnotationContent(NEW)), opened(create))
        assertEquals(
            panelWith(AnnotationContent(draft = NEW, id = 4, before = OLD)),
            opened(change),
        )
        assertEquals(null, opened(change.copy(place = null)))
    }

    @Test
    fun `a query opens in the console with its name, also one of log lines`() {
        val graph = QueryLog.Saved(name = "Down", expression = "up == 0", mode = ConsoleQuery.Mode.GRAPH)
        val lines = graph.copy(expression = """{app="web"}""", mode = null, language = QueryLanguage.LOGQL)
        val name = Prefill("Down", ORIGIN)

        assertEquals(
            ConsoleKey(ConsoleQuery("up == 0", ConsoleQuery.Mode.GRAPH), name),
            opened(SuggestedAction.SaveQuery(graph)),
        )
        assertEquals(
            ConsoleKey(ConsoleQuery("""{app="web"}""", language = QueryLanguage.LOGQL), name),
            opened(SuggestedAction.SaveQuery(lines)),
        )
    }

    @Test
    fun `an action without a form opens nothing`() {
        val actions =
            listOf(
                SuggestedAction.EndSilence(SILENCE),
                SuggestedAction.DeleteAnnotation(id = 4, before = OLD),
                SuggestedAction.Star(uid = "node", dashboard = "Node", isStarred = true),
                SuggestedAction.CreateAnnotation(NamedTarget.Organisation, NEW),
            )

        assertEquals(listOf(null, null, null, null), actions.map(::opened))
    }

    private fun panelWith(content: AnnotationContent) =
        FullScreenPanelKey(uid = "node", panel = "1", prefill = Prefill(content, ORIGIN))

    private fun opened(action: SuggestedAction): NavKey? {
        val backStack = mutableListOf<NavKey>()
        BackStackNavigator(backStack).openForm(FORM, action)
        return backStack.singleOrNull()
    }
}
