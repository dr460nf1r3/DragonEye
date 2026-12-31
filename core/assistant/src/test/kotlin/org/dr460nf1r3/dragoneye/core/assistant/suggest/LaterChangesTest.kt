package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

private val OUTDATED = SuggestionStatus.Refused(SuggestionStatus.Reason.OUTDATED)
private val RENEWED = SuggestionStatus.Open(isRenewed = true)

/** What the card is about changed after the suggestion, so the tap of the user does not mean it. */
class LaterChangesTest {
    @Test
    fun `an annotation that another person changed is neither changed nor deleted`() =
        runTest {
            val inputs =
                listOf("""{"kind": "DELETE", "id": 4}""", """{"kind": "CHANGE", "id": 4, "text": "New"}""")
            val now = listOf(listOf(OLD_EVENT.copy(text = "Another")), emptyList())
            inputs.forEach { input ->
                now.forEach { events ->
                    val bench = benchWithAnnotation(input)
                    bench.annotations.listed = Outcome.Success(events)

                    bench.confirm()

                    assertEquals(input, OUTDATED, bench.suggestion.status)
                    assertEquals(input, mapOf(4L to OLD_EVENT.toDraft()), bench.editor.annotations)
                }
            }
        }

    /** The newest annotations of all dashboards can be other ones by now. */
    @Test
    fun `the app looks for an annotation in its dashboard`() =
        runTest {
            val bench = AssistantBench(this)
            bench.suggestFor(OLD_EVENT.copy(dashboardUid = "nodes"), """{"kind": "DELETE", "id": 4}""")

            bench.confirm()

            assertEquals(
                "nodes",
                bench.annotations.listRequests
                    .last()
                    .dashboardUid,
            )
        }

    @Test
    fun `the notifications that the user changed after the suggestion stay`() =
        runTest {
            val bench = AssistantBench(this)
            bench.suggest(ToolName.SUGGEST_NOTIFICATION_RULE, NODE_ALERTS)
            bench.notifications.updateState(PROFILE.id) { it.copy(matchers = OWN_MATCHERS) }

            bench.confirm()

            assertEquals(OUTDATED, bench.suggestion.status)
            assertEquals(
                ProfileNotifications(matchers = OWN_MATCHERS),
                bench.notifications.state(PROFILE.id).first(),
            )
        }

    /** An undo would remove the star that the user set on another device. */
    @Test
    fun `a star that is already there is not set again`() =
        runTest {
            val bench = AssistantBench(this)
            bench.suggestStar()
            bench.catalog.dashboards.replaceAll { it.copy(isStarred = true) }

            bench.confirm()

            assertEquals(OUTDATED, bench.suggestion.status)
        }

    @Test
    fun `the check of an old suggestion reads again what it is about`() =
        runTest {
            LATER_CHANGES.forEach { (name, case) ->
                val bench = AssistantBench(this)
                case.suggest(bench)
                bench.clock.pass(Duration.ofMinutes(15))
                bench.check()
                assertEquals(name, RENEWED, bench.suggestion.status)

                bench.clock.pass(Duration.ofMinutes(15))
                case.change(bench)
                bench.check()
                assertEquals(name, OUTDATED, bench.suggestion.status)
            }
        }

    private fun TestScope.benchWithAnnotation(input: String) =
        AssistantBench(this).apply { suggestFor(OLD_EVENT, input) }
}
