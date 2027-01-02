package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.annotate
import org.dr460nf1r3.dragoneye.core.assistant.dashboard
import org.dr460nf1r3.dragoneye.core.assistant.failureOf
import org.dr460nf1r3.dragoneye.core.assistant.panel
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

class OtherSuggestionsTest {
    @Test
    fun `a new annotation goes to its panel, and Undo deletes it`() =
        runTest {
            val bench = AssistantBench(this)
            val input =
                """{"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": "Deployed", "tags": ["a"], "time": "now-1m"}"""
            val suggestion = bench.annotate(input)
            assertNull(suggestion.alerts)
            assertEquals(emptyMap<Long, Any>(), bench.editor.annotations)

            bench.confirm()
            val draft = AnnotationDraft(text = "Deployed", tags = listOf("a"), start = NOW.minusSeconds(60), end = null)
            assertEquals(mapOf(1L to draft), bench.editor.annotations)
            assertEquals(listOf(AnnotationTarget.OfPanel("nodes", 7)), bench.editor.targets)

            bench.undo()
            assertEquals(emptyMap<Long, Any>(), bench.editor.annotations)
        }

    /** Most alerts have no panel. */
    @Test
    fun `a new annotation can be for a whole dashboard or for no dashboard`() =
        runTest {
            val targets =
                mapOf(
                    """"dashboard": "nodes", """ to AnnotationTarget.OfDashboard("nodes"),
                    "" to AnnotationTarget.Organisation,
                )
            targets.forEach { (dashboard, target) ->
                val bench = AssistantBench(this)
                val suggestion = bench.annotate("""{"kind": "CREATE", $dashboard"text": "Cause", "tags": ["a"]}""")
                assertNull("No screen has its form", (suggestion.action as SuggestedAction.CreateAnnotation).place)
                assertEquals(emptyList<Any>(), bench.editor.targets)

                bench.confirm()
                assertEquals(listOf(target), bench.editor.targets)
                bench.undo()
                assertEquals(emptyMap<Long, Any>(), bench.editor.annotations)
            }
        }

    /** Grafana decides without a dashboard, because the app knows only the rights of a dashboard. */
    @Test
    fun `a refusal of Grafana is on the card, and the user can confirm again`() =
        runTest {
            val bench = AssistantBench(this)
            bench.annotate("""{"kind": "CREATE", "text": "Cause", "tags": ["a"]}""")
            bench.editor.error = StackError.Forbidden("Access denied to save the annotation")

            bench.confirm()

            assertEquals(
                SuggestionStatus.Open(error = StackError.Forbidden("Access denied to save the annotation")),
                bench.suggestion.status,
            )
        }

    @Test
    fun `changes and deletes an annotation without an undo`() =
        runTest {
            val bench = AssistantBench(this)
            val event =
                ChartEvent.Annotation(start = NOW, end = null, text = "Old", tags = listOf("a"), color = "red", id = 4)
            bench.annotations.listed = Outcome.Success(listOf(event))
            bench.editor.annotations[4] = AnnotationDraft(text = "Old", tags = listOf("a"), start = NOW, end = null)

            bench.suggest(ToolName.SUGGEST_ANNOTATION, """{"kind": "CHANGE", "id": 4, "text": "New"}""")
            bench.confirm()
            assertEquals(SuggestionStatus.Done(undo = null), bench.suggestion.status)
            assertEquals(
                "New" to listOf("a"),
                bench.editor.annotations
                    .getValue(4)
                    .run { text to tags },
            )

            bench.suggest(ToolName.SUGGEST_ANNOTATION, """{"kind": "DELETE", "id": 4}""")
            bench.confirm()
            assertEquals(emptyMap<Long, Any>(), bench.editor.annotations)
        }

    @Test
    fun `an annotation that cannot be written is no suggestion`() =
        runTest {
            val bench = AssistantBench(this)
            bench.catalog.dashboards += dashboard(panel("cpu"))
            val problems =
                mapOf(
                    """"kind": "CREATE", "dashboard": "nodes", "panel": "x", "text": "a"""" to "no such panel",
                    """"kind": "CREATE", "dashboard": "nodes", "panel": "cpu"""" to "needs a text",
                    """"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": " """" to "text is empty",
                    """"kind": "CREATE", "panel": "cpu", "text": "a", "tags": ["a"]""" to "needs its dashboard",
                    """"kind": "CREATE", "text": "a"""" to "needs a tag",
                    """"kind": "CREATE", "text": "a", "tags": [" "]""" to "needs a tag",
                    """"kind": "DELETE", "id": 9""" to "no annotation with this ID",
                    """"kind": "CHANGE"""" to "CHANGE needs an ID",
                    """"kind": "CHANGE", "id": 1, "time": "now", "end": "now-1h"""" to "end is not after",
                )
            problems.forEach { (input, reason) ->
                val failure = bench.failureOf(ToolName.SUGGEST_ANNOTATION, "{$input}")
                assertTrue("$input: $failure", reason in failure)
            }

            bench.catalog.dashboards.replaceAll { it.copy(annotationRights = AnnotationRights()) }
            listOf("", """"panel": "cpu", """).forEach { panel ->
                val input = """{"kind": "CREATE", "dashboard": "nodes", $panel"text": "a"}"""
                assertTrue("may not add" in bench.failureOf(ToolName.SUGGEST_ANNOTATION, input))
            }
        }

    @Test
    fun `a star can be set and taken back`() =
        runTest {
            val bench = AssistantBench(this)
            bench.catalog.dashboards += dashboard()

            val same = bench.failureOf(ToolName.SUGGEST_STAR, """{"dashboard": "nodes", "isStarred": false}""")
            assertEquals("The dashboard is already like this.", same)

            bench.suggest(ToolName.SUGGEST_STAR, """{"dashboard": "nodes", "isStarred": true}""")
            bench.confirm()
            assertTrue(
                bench.catalog.dashboards
                    .single()
                    .isStarred,
            )
            bench.undo()
            assertFalse(
                bench.catalog.dashboards
                    .single()
                    .isStarred,
            )
        }

    @Test
    fun `Undo gives a replaced query back`() =
        runTest {
            val bench = AssistantBench(this)
            val old = QueryLog.Saved(name = "Load", expression = "node_load1", mode = ConsoleQuery.Mode.TABLE)
            bench.queries.update(PROFILE.id) { it.copy(saved = listOf(old)) }

            suspend fun saved() =
                bench.queries
                    .log(PROFILE.id)
                    .first()
                    .saved

            bench
                .suggest(
                    ToolName.SUGGEST_SAVED_QUERY,
                    """{"name": "Load", "expression": "node_load5", "language": "PROMQL"}""",
                )
            assertEquals(listOf(old), saved())
            bench.confirm()
            assertEquals(listOf(old.copy(expression = "node_load5", mode = ConsoleQuery.Mode.GRAPH)), saved())
            bench.undo()
            assertEquals(listOf(old), saved())
        }

    /** The card shows the query that it replaces, and the user has another one with this name by now. */
    @Test
    fun `a saved query that the user changed is neither replaced nor taken back`() =
        runTest {
            val bench = AssistantBench(this)
            val own = QueryLog.Saved(name = "Load", expression = "own", mode = ConsoleQuery.Mode.TABLE)
            val input = """{"name": "Load", "expression": "node_load5", "language": "PROMQL"}"""

            suspend fun saved() =
                bench.queries
                    .log(PROFILE.id)
                    .first()
                    .saved

            bench.suggest(ToolName.SUGGEST_SAVED_QUERY, input)
            bench.queries.update(PROFILE.id) { it.withSaved(own) }
            bench.confirm()
            assertEquals(listOf(own), saved())
            assertEquals(SuggestionStatus.Refused(SuggestionStatus.Reason.OUTDATED), bench.suggestion.status)

            bench.suggest(ToolName.SUGGEST_SAVED_QUERY, input)
            bench.confirm()
            val later = own.copy(expression = "later")
            bench.queries.update(PROFILE.id) { it.withSaved(later) }
            bench.undo()
            assertEquals(listOf(later), saved())
        }

    @Test
    fun `Undo keeps a part of the notifications that the user changed again`() =
        runTest {
            val bench = AssistantBench(this)
            bench.suggest(
                ToolName.SUGGEST_NOTIFICATION_RULE,
                """
                {"matchers": ["job=\"node\""],
                 "severities": [{"severity": "WARNING", "usual": "SILENT", "quiet": "NONE"}],
                 "quietHours": {"start": "22:00", "end": "06:30"}}
                """.trimIndent(),
            )
            bench.confirm()

            val matchers = listOf(LabelMatcher(name = "job", value = "own"))
            val rule = AlertSeverity.WARNING to SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SOUND)
            val hours = QuietHours(start = LocalTime.of(20, 0), end = LocalTime.of(5, 0))
            bench.notifications.updateState(PROFILE.id) { it.copy(matchers = matchers) }
            bench.notifications.updateRules { it.copy(severities = mapOf(rule), quietHours = hours) }
            bench.undo()

            assertEquals(
                matchers,
                bench.notifications
                    .state(PROFILE.id)
                    .first()
                    .matchers,
            )
            val rules = bench.notifications.rules.value
            assertEquals(mapOf(rule) to hours, rules.severities to rules.quietHours)
        }

    /** A query for lines opens in the log explorer, which has no kinds. */
    @Test
    fun `a query for log lines has no mode, and Undo removes a new one`() =
        runTest {
            val bench = AssistantBench(this)
            val input = """{"name": "Errors", "expression": "{job=\"node\"}", "language": "LOGQL"}"""

            bench.suggest(ToolName.SUGGEST_SAVED_QUERY, input)
            bench.confirm()
            val saved =
                QueryLog
                    .Saved(name = "Errors", expression = "{job=\"node\"}", mode = null, language = QueryLanguage.LOGQL)
            assertEquals(
                listOf(saved),
                bench.queries
                    .log(PROFILE.id)
                    .first()
                    .saved,
            )

            bench.undo()
            assertEquals(QueryLog(), bench.queries.log(PROFILE.id).first())
        }

    @Test
    fun `changes only the named parts of the notifications, and Undo restores them`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.receivers += "night"
            val input =
                """
                {"receivers": ["night"], "matchers": ["job=\"node\""],
                 "severities": [{"severity": "WARNING", "usual": "SILENT", "quiet": "NONE"}],
                 "quietHours": {"start": "22:00", "end": "06:30", "days": ["FRIDAY"]}}
                """.trimIndent()

            bench.suggest(ToolName.SUGGEST_NOTIFICATION_RULE, input)
            assertEquals(NotificationRules(), bench.notifications.rules.value)
            bench.confirm()

            val state = bench.notifications.state(PROFILE.id).first()
            assertEquals(
                setOf("night") to listOf(LabelMatcher(name = "job", value = "node")),
                state.receivers to state.matchers,
            )
            assertEquals("The relay needs the matchers", 1, bench.registrations)
            val rules = bench.notifications.rules.value
            val warning = AlertSeverity.WARNING to SeverityRule(usual = Delivery.SILENT, quiet = Delivery.NONE)
            assertEquals(mapOf(warning), rules.severities)
            val hours =
                QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(6, 30), days = setOf(DayOfWeek.FRIDAY))
            assertEquals(hours, rules.quietHours)

            bench.notifications.updateRules { it.copy(areWatchActionsEnabled = false) }
            bench.undo()

            assertEquals(ProfileNotifications(), bench.notifications.state(PROFILE.id).first())
            val after = bench.notifications.rules.value
            assertNull(after.quietHours)
            assertEquals(
                SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SILENT),
                after.severities[AlertSeverity.WARNING],
            )
            assertFalse("Another change stays", after.areWatchActionsEnabled)
        }

    @Test
    fun `a notification rule with an unknown receiver, a wrong time or no change is no suggestion`() =
        runTest {
            val bench = AssistantBench(this)

            val receiver = bench.failureOf(ToolName.SUGGEST_NOTIFICATION_RULE, """{"receivers": ["night"]}""")
            val time =
                bench
                    .failureOf(
                        ToolName.SUGGEST_NOTIFICATION_RULE,
                        """{"quietHours": {"start": "10 pm", "end": "06:00"}}""",
                    )
            val same = bench.failureOf(ToolName.SUGGEST_NOTIFICATION_RULE, """{"hasNoQuietHours": true}""")

            assertTrue(receiver, "no receiver [night]" in receiver)
            assertTrue(time, "`10 pm` is no time" in time)
            assertTrue(same, "already like this" in same)
        }
}
