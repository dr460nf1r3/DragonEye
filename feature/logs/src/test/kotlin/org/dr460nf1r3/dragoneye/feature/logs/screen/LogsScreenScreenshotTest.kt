package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.logs.LINES
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_NOW
import org.dr460nf1r3.dragoneye.feature.logs.NGINX
import org.dr460nf1r3.dragoneye.feature.logs.answerOf
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelChoices
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.openState
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

private const val PARSED = """{job="nginx"} | json | status >= 500 | line_format "{{.request_path}}""""
private val PARSE_ERROR = StackError.QueryFailed("parse error at line 1, col 14: syntax error: unexpected IDENTIFIER")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LogsScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val lines = openState()
    private val code = openState(PARSED, LogResult(answerOf(expression = PARSED)))
    private val empty = openState(expression = "", result = LogResult())
    private val nothing = openState(result = LogResult(answerOf(emptyList())))
    private val loading = openState(result = LogResult(isRunning = true))
    private val error = openState("""{job="nginx"} json""", LogResult(problem = PARSE_ERROR))
    private val noLabels = LogsState.NoLabels(listOf("instance", "namespace", "pod"))
    private val numbers =
        openState($$"""sum by (job) (count_over_time({job=~".+"} |= "error" [$__auto]))""", LogResult())
            .copy(isForNumbers = true)
    private val oneLine = lines.copy(settings = LogSettings(isWrapped = false))

    @Test
    fun lines() = screen("lines", lines)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun linesDark() = screen("lines_dark", lines)

    @Test
    @Config(fontScale = 2f)
    fun linesLargeFont() = screen("lines_large_font", lines)

    @Test
    @Config(qualifiers = WIDE)
    fun linesWide() = screen("lines_wide", lines)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun linesGerman() = screen("lines_german", lines)

    @Test
    fun code() = screen("code", code)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun codeDark() = screen("code_dark", code)

    @Test
    @Config(fontScale = 2f)
    fun codeLargeFont() = screen("code_large_font", code)

    @Test
    fun oneLine() = screen("one_line", oneLine)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun oneLineDark() = screen("one_line_dark", oneLine)

    @Test
    @Config(qualifiers = WIDE)
    fun oneLineWide() = screen("one_line_wide", oneLine)

    @Test
    fun empty() = screen("empty", empty)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun emptyDark() = screen("empty_dark", empty)

    @Test
    @Config(fontScale = 2f)
    fun emptyLargeFont() = screen("empty_large_font", empty)

    @Test
    @Config(qualifiers = WIDE)
    fun emptyWide() = screen("empty_wide", empty)

    @Test
    fun nothing() = screen("nothing", nothing)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun nothingDark() = screen("nothing_dark", nothing)

    @Test
    @Config(fontScale = 2f)
    fun nothingLargeFont() = screen("nothing_large_font", nothing)

    @Test
    fun loading() = screen("loading", loading)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun loadingDark() = screen("loading_dark", loading)

    @Test
    fun error() = screen("error", error)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun errorDark() = screen("error_dark", error)

    @Test
    @Config(fontScale = 2f)
    fun errorLargeFont() = screen("error_large_font", error)

    @Test
    @Config(qualifiers = WIDE)
    fun errorWide() = screen("error_wide", error)

    @Test
    fun forbidden() = screen("forbidden", openState(result = LogResult(problem = StackError.Forbidden(reason = null))))

    @Test
    fun oldLines() =
        screen("old_lines", openState("""{job="nginx"} json""", LogResult(answerOf(), problem = PARSE_ERROR)))

    @Test
    fun gap() {
        val time = LINES[1].time
        val query =
            LogQuery(
                source = "loki",
                expression = NGINX,
                range = TimeRange(start = LOGS_NOW.minusSeconds(3600), end = LOGS_NOW),
                limit = 2,
            )
        val same = LINES.take(2).map { it.copy(time = time) }
        val paging =
            LogPaging(query)
                .with(LogPage(same, limit = 2))
                .with(LogPage(same, limit = 2))
                .with(LogPage(LINES.drop(2).take(1), limit = 2))
        screen("gap", openState("""{job="nginx"}""", LogResult(answerOf(paging, query))))
    }

    @Test
    fun olderLines() =
        screen(
            "older",
            openState(NODE_ONLY, LogResult(answerOf(LINES.take(3), isFullPage = true), isLoadingOlder = true)),
        )

    @Test
    fun olderError() =
        screen(
            "older_error",
            openState(
                expression = NODE_ONLY,
                result = LogResult(answerOf(LINES.take(3), isFullPage = true), olderProblem = StackError.Unreachable),
            ),
        )

    @Test
    fun noSource() = screen("no_source", LogsState.NoSource)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun noSourceDark() = screen("no_source_dark", LogsState.NoSource)

    @Test
    @Config(fontScale = 2f)
    fun noSourceLargeFont() = screen("no_source_large_font", LogsState.NoSource)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun noSourceGerman() = screen("no_source_german", LogsState.NoSource)

    @Test
    fun noLabels() = screen("no_labels", noLabels)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun noLabelsDark() = screen("no_labels_dark", noLabels)

    @Test
    @Config(fontScale = 2f)
    fun noLabelsLargeFont() = screen("no_labels_large_font", noLabels)

    @Test
    @Config(qualifiers = WIDE)
    fun noLabelsWide() = screen("no_labels_wide", noLabels)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun noLabelsGerman() = screen("no_labels_german", noLabels)

    @Test
    fun linkFailed() = screen("link_failed", LogsState.Failed(StackError.Unreachable))

    @Test
    fun numbers() = screen("numbers", numbers)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun numbersDark() = screen("numbers_dark", numbers)

    @Test
    fun noProfile() = screen("no_profile", LogsState.NoProfile)

    @Test
    fun line() = openLine("line")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun lineDark() = openLine("line_dark")

    @Test
    @Config(fontScale = 2f)
    fun lineLargeFont() = openLine("line_large_font")

    @Test
    @Config(qualifiers = WIDE)
    fun lineWide() = openLine("line_wide")

    @Test
    fun display() {
        compose.setContent { Screen(lines) }
        compose.onNodeWithContentDescription("More").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Display and limit").performSemanticsAction(SemanticsActions.OnClick)
        compose.windowPicture("Logs_display")
    }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun displayDark() = settings("display_dark")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun displayGerman() = settings("display_german")

    @Test
    fun labelNames() = labels("names", LabelChoices(entries = listOf("host", "job", "level", "service_name")))

    @Test
    fun labelNamesMissing() =
        labels("names_missing", LabelChoices(entries = emptyList(), error = StackError.Unreachable))

    @Test
    fun labelValues() = values("values")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun labelValuesDark() = values("values_dark")

    @Test
    @Config(fontScale = 2f)
    fun labelValuesLargeFont() = values("values_large_font")

    @Test
    fun switchOff() =
        screen("not_in_builder", openState(draft = LogDraft("rate({", mode = LogDraft.Mode.CODE), result = LogResult()))

    private fun settings(name: String) {
        compose.setContent {
            Themed { SettingsSheet(settings = LogSettings(isWrapped = false), onChange = {}, onDismiss = {}) }
        }
        compose.windowPicture("Logs_$name")
    }

    private fun values(name: String) {
        val choices = LabelChoices(label = "host", entries = listOf("db-1", "web-1", "web-2", "web-3"))
        compose.setContent { Screen(lines.copy(choices = choices)) }
        compose.onNodeWithText("""host=~"web-1|web-2"""").performSemanticsAction(SemanticsActions.OnClick)
        compose.windowPicture("Logs_$name")
    }

    private fun labels(
        name: String,
        choices: LabelChoices,
    ) {
        compose.setContent { Screen(lines.copy(choices = choices)) }
        compose.onNodeWithText("Add label").performSemanticsAction(SemanticsActions.OnClick)
        compose.windowPicture("Logs_$name")
    }

    private fun openLine(name: String) {
        compose.setContent { Screen(openState(NODE_ONLY)) }
        compose.onNodeWithText("upstream timed out", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.windowPicture("Logs_$name")
    }

    private fun screen(
        name: String,
        state: LogsState,
    ) = picture("Logs_$name") { Content(state) }

    private companion object {
        const val NODE_ONLY = """{job="nginx"}"""
    }
}

@Composable
private fun Screen(state: LogsState) {
    Themed { Content(state) }
}

@Composable
private fun Content(state: LogsState) {
    val text = (state as? LogsState.Open)?.run { draft.expression }.orEmpty()
    val isFromLink = state is LogsState.NoLabels || state is LogsState.Failed
    val actions = if (isFromLink) LogsActions(onBack = {}) else LogsActions()
    LogsScreen(state = state, text = TextFieldState(text), zone = ZoneOffset.UTC, actions = actions)
}
