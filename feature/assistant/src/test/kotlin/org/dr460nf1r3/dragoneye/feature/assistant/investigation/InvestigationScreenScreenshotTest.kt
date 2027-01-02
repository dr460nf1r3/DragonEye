package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatActions
import org.dr460nf1r3.dragoneye.feature.assistant.chat.NOW
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion.CAUSE
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.WIDE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private const val HARMLESS =
    "The nightly backup uses the processor of db1 each day at this time and ends in about 20 minutes."

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE_DARK)
class InvestigationScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val silent = investigation(judged(Verdict.Advice.CAN_BE_SILENCED, HARMLESS))
    private val calm =
        answers(
            FIRST_ANSWER.copy(
                texts =
                    listOf(
                        "The load of **db1** rises each night at 11:40 and falls again at about 12:20. The backup " +
                            "that runs in this time is the same as on the last seven days, and no query is slower.",
                    ),
            ),
        )

    @Test
    @DocumentationImage
    fun `step in`() = screen("Investigation_step_in", shown())

    /** The window is higher than a phone, so the card below the answer is visible. */
    @Test
    @DocumentationImage
    @Config(qualifiers = "w411dp-h1500dp-night-xhdpi")
    fun `annotation with the cause`() =
        screen(
            "Investigation_annotation",
            shown(chat = answers(FIRST_ANSWER.copy(suggestions = listOf(suggestion(CAUSE))))),
        )

    @Test
    @Config(qualifiers = PHONE)
    fun light() = screen("Investigation_light", shown())

    @Test
    @DocumentationImage
    fun `can be silenced`() = screen("Investigation_can_be_silenced", shown(silent, calm))

    @Test
    fun `not clear, without a reason and without the chat`() =
        screen(
            "Investigation_not_clear",
            shown(investigation(judged(Verdict.Advice.NOT_CLEAR, reason = null)), NO_CHAT),
        )

    @Test
    fun running() {
        val state = InvestigationState.Running(NOW - Duration.ofMinutes(1))
        screen("Investigation_running", shown(investigation(state), NO_CHAT))
    }

    @Test
    fun waiting() = screen("Investigation_waiting", shown(investigation(InvestigationState.Waiting), NO_CHAT))

    @Test
    fun failed() = screen("Investigation_failed", shown(failure(InvestigationProblem.TOOK_TOO_LONG), NO_CHAT))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun `failed and offline in german`() =
        screen(
            "Investigation_failed_german",
            shown(failure(InvestigationProblem.UNREACHABLE), NO_CHAT.copy(isOffline = true)),
        )

    @Test
    fun over() = screen("Investigation_over", InvestigationPage.Over)

    @Test
    @DocumentationImage
    fun `follow-up`() = screen("Investigation_follow_up", shown(chat = answers(FIRST_ANSWER, FOLLOW_UP)))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun `group in german`() = screen("Investigation_group_german", shown(group()))

    @Test
    @Config(qualifiers = "w320dp-h1400dp-night-xhdpi", fontScale = 2f)
    fun `large font`() = screen("Investigation_large_font", shown(silent, calm))

    @Test
    @Config(qualifiers = WIDE_DARK)
    fun wide() = screen("Investigation_wide", shown())

    private fun failure(problem: InvestigationProblem) = investigation(InvestigationState.Failed(problem))

    private fun group() =
        investigation(
            alerts = listOf(firing(), firing(name = "PostgresDown", summary = "Postgres on db1 does not answer")),
        )

    private fun screen(
        name: String,
        page: InvestigationPage,
    ) {
        val alerts = ROWS_OF_OTHER_MODULE
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    InvestigationScreen(
                        page = page,
                        draft = TextFieldState(),
                        actions = ChatActions(),
                        alerts = alerts,
                        onBack = {},
                    )
                }
            }
        }
        compose.windowPicture(name)
    }
}

private val ROWS_OF_OTHER_MODULE =
    InvestigatedAlerts(
        rows = { _, alerts ->
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap)) {
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    alerts.forEachIndexed { index, alert ->
                        ListRow(
                            onClick = {},
                            shapes = ListItemDefaults.segmentedShapes(index = index, count = alerts.size),
                            leadingContent = { StatusMark(Severity.CRITICAL, contentDescription = null) },
                            supportingContent = { Text("Critical · since 11:48 AM") },
                        ) { Text(alert.summary.orEmpty()) }
                    }
                }
                if (alerts.size == 1) {
                    ChipRow {
                        SecondButton("Acknowledge", onClick = {})
                        OtherButton("Silence", onClick = {})
                    }
                }
            }
        },
    )
