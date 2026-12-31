package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.health.navigation.StackHealthKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.SurroundingKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.QueryLogKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

private val RUN = hasText("Run")
private val LINE =
    LinePlace("loki", LogLine(time = Instant.EPOCH, text = "started", stream = LogStream(mapOf("job" to "node"))))
private val SETTINGS = hasText("Alerts on this phone")

/** The screens of the queries and of the stack health, with the real object graph. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class QueryScreenGraphTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }

    @Test
    fun `the bar opens the console, and its menu the other screens`() {
        app.addProfile()
        repeat(2) { app.goBack() }
        compose.onNodeWithText("Query").performClick()
        app.waitFor(RUN, "the bar does not open the console")
        app.waitFor(SIGNED_OUT, "the console does not know that the session is missing")

        listOf("Targets", "Rules", "Stack health", "Settings").forEach { entry ->
            compose.onNodeWithContentDescription("More").performClick()
            compose.onNodeWithText(entry).performClick()
            app.waitFor(hasText(entry), "the menu does not open $entry")
            compose.onNode(RUN).assertDoesNotExist()
            app.goBack()
            app.waitFor(RUN, "$entry has no way back")
        }
    }

    @Test
    fun `each screen opens with the real parts and leads to the login`() {
        app.addProfile()
        app.show(ConsoleKey(ConsoleQuery("up")))
        app.signInFrom("the console")
        app.show(QueryLogKey)
        app.signInFrom("the history")
        app.show(LogsKey(LogSearch("""{job="node"}""", source = "loki")))
        app.signInFrom("the logs")
        app.show(LogsKey(RelatedSearch(listOf(LabelMatcher(name = "job", value = "node")), LogSearch.LAST_HOUR)))
        app.waitFor(hasText("Open the profile"), "the logs of a label do not say that the data source is missing")
        app.show(SurroundingKey(LINE))
        app.signInFrom("the lines around a line")
        app.show(LogsKey())
        app.waitFor(hasText("Open the profile"), "the logs do not say that the data source is missing")
        app.show(StackHealthKey)
        app.waitFor(SIGNED_OUT, "the stack health does not open")
        app.show(TargetsKey())
        app.waitFor(SIGNED_OUT, "the targets do not open")
        app.show(RulesKey())
        app.waitFor(SIGNED_OUT, "the rules do not open")
    }

    @Test
    fun `the back gesture shows the screen before each new one`() {
        app.addProfile()
        val screens: Map<NavKey, SemanticsMatcher> =
            mapOf(
                ConsoleKey(ConsoleQuery("up")) to hasText("Query"),
                QueryLogKey to hasText("Queries"),
                LogsKey(LogSearch("""{job="node"}""", source = "loki")) to hasText("Logs"),
                LogsKey(RelatedSearch(emptyList(), LogSearch.LAST_HOUR)) to hasText("Logs"),
                SurroundingKey(LINE) to hasText("Surrounding lines"),
                TargetsKey() to hasText("Targets"),
                RulesKey() to hasText("Rules"),
                StackHealthKey to hasText("Stack health"),
                AlertListKey(listOf(LabelMatcher(name = "alertname", value = "Down"))) to hasText("Alerts"),
            )
        screens.forEach { (key, title) ->
            app.show(SettingsKey, key)
            app.waitFor(title, "$key does not open")
            compose.onNode(SETTINGS).assertDoesNotExist()

            val back = compose.activity.onBackPressedDispatcher
            compose.runOnUiThread {
                back.dispatchOnBackStarted(backEvent(progress = 0f))
                back.dispatchOnBackProgressed(backEvent(progress = 0.5f))
            }
            app.waitFor(SETTINGS, "the gesture on $key does not show the screen before")
            compose.onNode(title).assertExists()

            compose.runOnUiThread { back.onBackPressed() }
            compose.waitForIdle()
            compose.onNode(title).assertDoesNotExist()
        }
    }
}
